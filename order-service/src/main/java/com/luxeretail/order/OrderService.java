package com.luxeretail.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private static final Logger log =
            LoggerFactory.getLogger(OrderService.class);

    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final NotificationClient notificationClient;
    private final OrderRepository orders;

    public OrderService(
            OrderRepository orders,
            ProductClient productClient,
            InventoryClient inventoryClient,
            PaymentClient paymentClient,
            NotificationClient notificationClient) {

        this.orders = orders;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.notificationClient = notificationClient;
    }

    public Order placeOrder(OrderRequest request) {

        String customer = request.customerId().trim();
        Long productId = request.productId();
        int quantity = request.quantity();

        // STEP 1: Retrieve trusted product details.
        ProductClient.ProductInfo product =
                productClient.getProduct(productId);

        BigDecimal total = product.price()
                .multiply(BigDecimal.valueOf(quantity));

        // STEP 2: Create pending order.
        Instant now = Instant.now();

        Order order = orders.save(new Order(
                null,
                customer,
                productId,
                product.name(),
                quantity,
                total,
                "PENDING",
                "Checkout in progress",
                now,
                now
        ));

        Long orderId = order.id();

        log.info("Order {} created for customer {}", orderId, customer);

        // STEP 3: Reserve inventory.
        try {
            inventoryClient.reserve(orderId, productId, quantity);

        } catch (InventoryClient.OutOfStockException e) {

            order = finish(order, "OUT_OF_STOCK", e.getMessage());

            sendNotification(
                    customer,
                    orderId,
                    "ORDER_FAILED",
                    "Your order #" + orderId
                            + " could not be completed because the requested stock is unavailable."
            );

            return order;

        } catch (RestClientException e) {

            log.error(
                    "Inventory reservation outcome is uncertain for order {}. Manual review required.",
                    orderId,
                    e
            );

            order = finish(
                    order,
                    "INVENTORY_REQUIRES_REVIEW",
                    "Inventory reservation outcome could not be confirmed. Please reconcile the reservation before proceeding."
            );

            sendNotification(
                    customer,
                    orderId,
                    "ORDER_REQUIRES_REVIEW",
                    "We could not confirm the stock reservation for order #"
                            + orderId
                            + ". Please contact support."
            );

            return order;
        }

        // STEP 4: Process payment.
        PaymentClient.PaymentResult payment;

        try {
            payment = paymentClient.pay(orderId, customer, total);

        } catch (RestClientException e) {

            log.error(
                    "Payment outcome is uncertain for order {}. Stock reservation retained.",
                    orderId,
                    e
            );

            order = finish(
                    order,
                    "PAYMENT_REQUIRES_REVIEW",
                    "Payment outcome could not be confirmed. Reserved stock has been retained pending reconciliation."
            );

            sendNotification(
                    customer,
                    orderId,
                    "ORDER_REQUIRES_REVIEW",
                    "We could not confirm the payment outcome for order #"
                            + orderId
                            + ". Please contact support before placing another order."
            );

            return order;
        }

        // STEP 5: Handle an empty payment response.
        if (payment == null) {

            order = finish(
                    order,
                    "PAYMENT_REQUIRES_REVIEW",
                    "Payment service returned an empty response. Reserved stock has been retained pending reconciliation."
            );

            sendNotification(
                    customer,
                    orderId,
                    "ORDER_REQUIRES_REVIEW",
                    "We could not confirm the payment outcome for order #"
                            + orderId
                            + ". Please contact support."
            );

            return order;
        }

        // STEP 6: Handle declined payment.
        if (!payment.succeeded()) {

            return compensate(
                    order,
                    "PAYMENT_FAILED",
                    payment.message()
            );
        }

        // STEP 7: Payment succeeded. Confirm inventory.
        try {
            inventoryClient.confirm(orderId);

        } catch (RestClientException e) {

            log.error(
                    "Payment succeeded but inventory confirmation failed for order {}",
                    orderId,
                    e
            );

            order = finish(
                    order,
                    "CONFIRMATION_FAILED",
                    "Payment succeeded, but stock confirmation requires recovery."
            );

            sendNotification(
                    customer,
                    orderId,
                    "ORDER_FAILED",
                    "Payment for order #" + orderId
                            + " was successful, but stock confirmation is pending. Please contact support."
            );

            return order;
        }

        // STEP 8: Complete order.
        order = finish(
                order,
                "CONFIRMED",
                "Thank you! Your order is confirmed."
        );

        // STEP 9: Notify customer.
        sendNotification(
                customer,
                orderId,
                "ORDER_CONFIRMED",
                "Hi " + customer
                        + ", your order #" + orderId
                        + " for " + quantity + " x "
                        + product.name()
                        + " is confirmed. Total: Rs. " + total
        );

        return order;
    }

    // Compensating action: release inventory after confirmed payment failure.
    private Order compensate(
            Order order,
            String status,
            String reason) {

        Order result;

        try {
            inventoryClient.release(order.id());

            result = finish(
                    order,
                    status,
                    reason + " Reserved stock was released."
            );

        } catch (RestClientException e) {

            log.error(
                    "Stock release failed for order {}",
                    order.id(),
                    e
            );

            result = finish(
                    order,
                    "FAILED",
                    reason + " Stock release requires recovery."
            );
        }

        sendNotification(
                result.customerId(),
                result.id(),
                "ORDER_FAILED",
                "Your order #" + result.id()
                        + " could not be completed. "
                        + result.message()
        );

        return result;
    }

    // Notification errors must never reverse an order outcome.
    private void sendNotification(
            String customerId,
            Long orderId,
            String type,
            String message) {

        try {
            notificationClient.send(
                    customerId,
                    orderId,
                    type,
                    message
            );

        } catch (RestClientException e) {

            log.warn(
                    "Notification failed for order {}: {}",
                    orderId,
                    e.getMessage()
            );
        }
    }

    public List<Order> findAll() {
        return orders.findAll(Sort.by("id"));
    }

    public Order findById(Long id) {
        return orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order " + id + " not found"
                ));
    }

    private Order finish(
            Order order,
            String status,
            String message) {

        Order finished = orders.save(
                order.withStatus(status, message)
        );

        log.info("Order {} -> {}", finished.id(), status);

        return finished;
    }
}

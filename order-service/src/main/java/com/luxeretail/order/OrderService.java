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

/**
 * THE CHECKOUT - this is where all the microservices work together.
 *
 *   1. Ask PRODUCT for the price             (GET  product-service /api/products/{id})
 *   2. Ask INVENTORY to put the items aside  (POST inventory-service /api/inventory/reserve)
 *        not enough? -> OUT_OF_STOCK, stop. Nothing was charged.
 *   3. Ask PAYMENT to charge the customer    (POST payment-service /api/payments/process)
 *        declined?   -> tell INVENTORY to give the items back -> PAYMENT_FAILED
 *   4. CONFIRMED! Ask NOTIFICATION to send a message (POST notification-service /api/notifications)
 *
 * Step 3's "give the items back" is called a COMPENSATING ACTION. Each service
 * has its OWN database, so we can't undo everything with one database "rollback".
 * Instead we undo each finished step by hand. This pattern is called a SAGA.
 *
 * The order is saved in order_db as PENDING before step 2, so it gets its
 * id from the database. That id is sent to the Payment Service, which uses it
 * to make sure one order is never charged twice. At the end the row is
 * updated with the final status.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final NotificationClient notificationClient;

    private final OrderRepository orders;

    public OrderService(OrderRepository orders, ProductClient productClient, InventoryClient inventoryClient,
                        PaymentClient paymentClient, NotificationClient notificationClient) {
        this.orders = orders;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.notificationClient = notificationClient;
    }

    public Order placeOrder(OrderRequest request) {
        checkRequest(request);
        String customer = request.customerId();
        Long productId = request.productId();
        int quantity = request.quantity();

        // ---- Step 1: price comes from the Product Service, never from the browser ----
        ProductClient.ProductInfo product = productClient.getProduct(productId);
        BigDecimal total = product.price().multiply(BigDecimal.valueOf(quantity));

        // Save the order now, so it has an id (from the database) for the next steps
        Order order = orders.save(new Order(null, customer, productId, product.name(), quantity, total,
                "PENDING", "Checkout in progress", Instant.now()));
        Long orderId = order.id();
        log.info("Order {}: {} wants {} x {} (total {})", orderId, customer, quantity, product.name(), total);

        // ---- Step 2: reserve stock ----
        try {
            inventoryClient.reserve(productId, quantity);
        } catch (InventoryClient.OutOfStockException e) {
            return finish(order, "OUT_OF_STOCK", e.getMessage());
        } catch (RestClientException inventoryServiceDown) {
            finish(order, "FAILED", "Inventory service is unavailable. Nothing was charged.");
            throw inventoryServiceDown;   // ErrorHandler replies 503, as before
        }

        // ---- Step 3: take payment ----
        PaymentClient.PaymentResult payment;
        try {
            payment = paymentClient.pay(orderId, customer, total);
        } catch (RestClientException paymentServiceDown) {
            inventoryClient.release(productId, quantity);   // compensate: undo step 2
            return finish(order, "FAILED",
                    "Payment service is unavailable. Your items were put back on the shelf.");
        }

        if (!payment.succeeded()) {
            inventoryClient.release(productId, quantity);   // compensate: undo step 2
            return finish(order, "PAYMENT_FAILED",
                    payment.message() + ". Your items were put back on the shelf.");
        }

        // ---- Step 4: success! ----
        order = finish(order, "CONFIRMED", "Thank you! Your order is confirmed.");

        // A failed email must not cancel a paid order, so we only log the problem
        try {
            notificationClient.send(customer, orderId,
                    "Hi " + customer + ", your order #" + orderId + " for " + quantity + " x "
                            + product.name() + " is confirmed. Total: Rs. " + total);
        } catch (RestClientException e) {
            log.warn("Order {} is confirmed but the notification could not be sent: {}", orderId, e.getMessage());
        }
        return order;
    }

    public List<Order> findAll() {
        return orders.findAll(Sort.by("id"));
    }

    public Order findById(Long id) {
        return orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order " + id + " not found"));
    }

    /** Saves the final status of the order (an UPDATE of its row). */
    private Order finish(Order order, String status, String message) {
        Order finished = orders.save(order.withStatus(status, message));
        log.info("Order {} -> {}", finished.id(), status);
        return finished;
    }

    private static void checkRequest(OrderRequest request) {
        if (request.customerId() == null || request.customerId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId is required");
        }
        if (request.productId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "productId is required");
        }
        if (request.quantity() < 1 || request.quantity() > 10) {
            // Flash-sale rule: max 10 of one item per order, so one person can't buy everything
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantity must be between 1 and 10");
        }
    }
}

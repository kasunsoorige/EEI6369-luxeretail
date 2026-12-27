package com.luxeretail.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final ProductClient products = mock(ProductClient.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final NotificationClient notifications = mock(NotificationClient.class);
    private final OrderRepository orders = mock(OrderRepository.class);

    private final OrderService orderService = new OrderService(
            orders,
            products,
            inventory,
            payments,
            notifications
    );

    @BeforeEach
    void fakeDatabase() {
        AtomicLong nextId = new AtomicLong(1);

        when(orders.save(any(Order.class))).thenAnswer(call -> {
            Order order = call.getArgument(0);

            return order.id() != null
                    ? order
                    : new Order(
                            nextId.getAndIncrement(),
                            order.customerId(),
                            order.productId(),
                            order.productName(),
                            order.quantity(),
                            order.totalAmount(),
                            order.status(),
                            order.message(),
                            order.createdAt(),
                            order.updatedAt()
                    );
        });
    }

    private static final ProductClient.ProductInfo PHONE =
            new ProductClient.ProductInfo(
                    1L,
                    "Galaxy Phone",
                    "Smartphone",
                    new BigDecimal("250000.00")
            );

    private static PaymentClient.PaymentResult paymentWithStatus(String status) {
        return new PaymentClient.PaymentResult(
                1L,
                1L,
                "kasun",
                BigDecimal.ONE,
                status,
                "Payment " + status,
                Instant.now()
        );
    }

    @Test
    void happyPath_orderIsConfirmedAndCustomerIsNotified() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        when(payments.pay(anyLong(), anyString(), any()))
                .thenReturn(paymentWithStatus("SUCCESS"));

        Order order = orderService.placeOrder(
                new OrderRequest("kasun", 1L, 2)
        );

        assertThat(order.status()).isEqualTo("CONFIRMED");
        assertThat(order.totalAmount()).isEqualByComparingTo("500000.00");
        assertThat(order.id()).isEqualTo(1L);

        verify(inventory).reserve(1L, 1L, 2);
        verify(payments).pay(eq(1L), eq("kasun"), any());
        verify(inventory).confirm(1L);

        verify(notifications).send(
                eq("kasun"),
                eq(1L),
                eq("ORDER_CONFIRMED"),
                anyString()
        );
    }

    @Test
    void outOfStock_customerIsNeverCharged() {
        when(products.getProduct(1L)).thenReturn(PHONE);

        doThrow(new InventoryClient.OutOfStockException(
                "Sorry, not enough stock left"
        )).when(inventory).reserve(1L, 1L, 2);

        Order order = orderService.placeOrder(
                new OrderRequest("kasun", 1L, 2)
        );

        assertThat(order.status()).isEqualTo("OUT_OF_STOCK");

        verify(payments, never()).pay(anyLong(), anyString(), any());

        verify(notifications).send(
                eq("kasun"),
                eq(1L),
                eq("ORDER_FAILED"),
                anyString()
        );
    }

    @Test
    void paymentDeclined_stockIsGivenBack() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        when(payments.pay(anyLong(), anyString(), any()))
                .thenReturn(paymentWithStatus("FAILED"));

        Order order = orderService.placeOrder(
                new OrderRequest("kasun", 1L, 5)
        );

        assertThat(order.status()).isEqualTo("PAYMENT_FAILED");

        verify(inventory).reserve(1L, 1L, 5);
        verify(inventory).release(1L);
        verify(inventory, never()).confirm(1L);

        verify(notifications).send(
                eq("kasun"),
                eq(1L),
                eq("ORDER_FAILED"),
                anyString()
        );
    }

    @Test
    void paymentServiceUnavailable_orderRequiresReviewAndStockIsRetained() {
        when(products.getProduct(1L)).thenReturn(PHONE);

        when(payments.pay(anyLong(), anyString(), any()))
                .thenThrow(new ResourceAccessException("connection refused"));

        Order order = orderService.placeOrder(
                new OrderRequest("kasun", 1L, 1)
        );

        assertThat(order.status()).isEqualTo("PAYMENT_REQUIRES_REVIEW");

        verify(inventory).reserve(1L, 1L, 1);
        verify(inventory, never()).release(1L);
        verify(inventory, never()).confirm(1L);

        verify(notifications).send(
                eq("kasun"),
                eq(1L),
                eq("ORDER_REQUIRES_REVIEW"),
                anyString()
        );
    }

    @Test
    void inventoryReservationOutcomeUncertain_orderRequiresReview() {
        when(products.getProduct(1L)).thenReturn(PHONE);

        doThrow(new ResourceAccessException("connection refused"))
                .when(inventory).reserve(1L, 1L, 1);

        Order order = orderService.placeOrder(
                new OrderRequest("kasun", 1L, 1)
        );

        assertThat(order.status()).isEqualTo("INVENTORY_REQUIRES_REVIEW");

        verify(payments, never()).pay(anyLong(), anyString(), any());
        verify(inventory, never()).release(1L);

        verify(notifications).send(
                eq("kasun"),
                eq(1L),
                eq("ORDER_REQUIRES_REVIEW"),
                anyString()
        );
    }
}

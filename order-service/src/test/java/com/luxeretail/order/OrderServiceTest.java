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

/**
 * Tests the checkout logic WITHOUT starting the other services.
 *
 * mock(...) creates a fake ("mock") client. We tell each fake what to answer,
 * then check that OrderService did the right thing - for example, that it
 * gave the stock back when the payment failed.
 *
 * The database is faked too: the mock OrderRepository hands out ids 1, 2, 3...
 * like PostgreSQL would, and returns whatever is saved.
 */
class OrderServiceTest {

    private final ProductClient products = mock(ProductClient.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final NotificationClient notifications = mock(NotificationClient.class);

    private final OrderRepository orders = mock(OrderRepository.class);

    private final OrderService orderService = new OrderService(orders, products, inventory, payments, notifications);

    @BeforeEach
    void fakeDatabase() {
        AtomicLong nextId = new AtomicLong(1);
        when(orders.save(any(Order.class))).thenAnswer(call -> {
            Order o = call.getArgument(0);
            return o.id() != null ? o : new Order(nextId.getAndIncrement(), o.customerId(), o.productId(),
                    o.productName(), o.quantity(), o.totalAmount(), o.status(), o.message(), o.createdAt());
        });
    }

    private static final ProductClient.ProductInfo PHONE =
            new ProductClient.ProductInfo(1L, "Galaxy Phone", "Smartphone", new BigDecimal("250000.00"));

    private static PaymentClient.PaymentResult paymentWithStatus(String status) {
        return new PaymentClient.PaymentResult(1L, 1L, "kasun", BigDecimal.ONE, status, "msg", Instant.now());
    }

    @Test
    void happyPath_orderIsConfirmedAndCustomerIsNotified() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        when(payments.pay(anyLong(), anyString(), any())).thenReturn(paymentWithStatus("SUCCESS"));

        Order order = orderService.placeOrder(new OrderRequest("kasun", 1L, 2));

        assertThat(order.status()).isEqualTo("CONFIRMED");
        assertThat(order.totalAmount()).isEqualByComparingTo("500000.00");   // 2 x 250,000
        assertThat(order.id()).isEqualTo(1L);
        verify(payments).pay(eq(1L), eq("kasun"), any());                   // the database id is the payment key
        verify(notifications).send(eq("kasun"), eq(1L), anyString());
    }

    @Test
    void outOfStock_customerIsNeverCharged() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        doThrow(new InventoryClient.OutOfStockException("Sorry, not enough stock left"))
                .when(inventory).reserve(1L, 2);

        Order order = orderService.placeOrder(new OrderRequest("kasun", 1L, 2));

        assertThat(order.status()).isEqualTo("OUT_OF_STOCK");
        verify(payments, never()).pay(anyLong(), anyString(), any());
    }

    @Test
    void paymentDeclined_stockIsGivenBack() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        when(payments.pay(anyLong(), anyString(), any())).thenReturn(paymentWithStatus("FAILED"));

        Order order = orderService.placeOrder(new OrderRequest("kasun", 1L, 5));

        assertThat(order.status()).isEqualTo("PAYMENT_FAILED");
        verify(inventory).release(1L, 5);                       // the saga "undo" step
        verify(notifications, never()).send(anyString(), anyLong(), anyString());
    }

    @Test
    void paymentServiceDown_stockIsGivenBack() {
        when(products.getProduct(1L)).thenReturn(PHONE);
        when(payments.pay(anyLong(), anyString(), any())).thenThrow(new ResourceAccessException("connection refused"));

        Order order = orderService.placeOrder(new OrderRequest("kasun", 1L, 1));

        assertThat(order.status()).isEqualTo("FAILED");
        verify(inventory).release(1L, 1);
    }
}

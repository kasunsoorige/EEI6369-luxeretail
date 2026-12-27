package com.luxeretail.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Calls the REST API and checks what the customer sees when another service fails. */
class OrderApiTest {

    private static final Order SAVED = new Order(1L, "kasun", 1L, "Galaxy Phone", 1,
            new BigDecimal("250000.00"), "PENDING", "Checkout in progress", Instant.now(), Instant.now());

    private final ProductClient products = mock(ProductClient.class);
    private final InventoryClient inventory = mock(InventoryClient.class);
    private final PaymentClient payments = mock(PaymentClient.class);
    private final NotificationClient notifications = mock(NotificationClient.class);
    private final OrderRepository orders = mock(OrderRepository.class);

    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new OrderController(
                    new OrderService(orders, products, inventory, payments, notifications)))
            .setControllerAdvice(new ErrorHandler())
            .build();

    @BeforeEach
    void setUp() {
        when(products.getProduct(1L)).thenReturn(new ProductClient.ProductInfo(
                1L, "Galaxy Phone", "Smartphone", new BigDecimal("250000.00")));
        when(orders.save(any(Order.class))).thenAnswer(call -> {
            Order order = call.getArgument(0);
            return order.id() == null ? SAVED : order;
        });
    }

    private void paymentReplies(String status) {
        when(payments.pay(anyLong(), anyString(), any())).thenReturn(new PaymentClient.PaymentResult(
                1L, 1L, "kasun", BigDecimal.ONE, status, "Payment " + status, Instant.now()));
    }

    private ResultActions placeOrder(int quantity) throws Exception {
        return api.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":\"kasun\",\"productId\":1,\"quantity\":%d}".formatted(quantity)));
    }

    @Test
    void orderIsConfirmedEvenWhenNotificationFails() throws Exception {
        paymentReplies("SUCCESS");
        doThrow(new ResourceAccessException("down")).when(notifications)
                .send(anyString(), anyLong(), anyString(), anyString());

        placeOrder(1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void emptyPaymentReplyRequiresReview() throws Exception {
        placeOrder(1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAYMENT_REQUIRES_REVIEW"));

        verify(inventory, never()).release(anyLong());
        verify(notifications).send(eq("kasun"), eq(1L), eq("ORDER_REQUIRES_REVIEW"), anyString());
    }

    @Test
    void failedStockConfirmationIsReportedAfterPayment() throws Exception {
        paymentReplies("SUCCESS");
        doThrow(new ResourceAccessException("down")).when(inventory).confirm(1L);

        placeOrder(1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMATION_FAILED"));
    }

    @Test
    void failedStockReleaseIsReportedAfterDeclinedPayment() throws Exception {
        paymentReplies("FAILED");
        doThrow(new ResourceAccessException("down")).when(inventory).release(1L);

        placeOrder(1).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void unavailableProductServiceReturns503() throws Exception {
        when(products.getProduct(1L)).thenThrow(new ResourceAccessException("down"));

        placeOrder(1).andExpect(status().isServiceUnavailable());

        verify(orders, never()).save(any());
    }

    @Test
    void invalidOrderNamesTheWrongField() throws Exception {
        placeOrder(11).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(startsWith("quantity: ")));
    }

    @Test
    void listsAndFindsOrders() throws Exception {
        when(orders.findAll(any(Sort.class))).thenReturn(List.of(SAVED));
        when(orders.findById(1L)).thenReturn(Optional.of(SAVED));

        api.perform(get("/api/orders")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
        api.perform(get("/api/orders/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("Galaxy Phone"));
        api.perform(get("/api/orders/99")).andExpect(status().isNotFound());
    }
}

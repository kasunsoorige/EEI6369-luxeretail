package com.luxeretail.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentRulesTest {

    private static final BigDecimal AMOUNT = new BigDecimal("100.00");
    private static final Payment SAVED = new Payment(
            5L, 1L, "kasun", AMOUNT, "SUCCESS", "Approved", Instant.now());

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentService service = new PaymentService(payments);

    static Stream<PaymentRequest> invalidRequests() {
        return Stream.of(
                null,
                new PaymentRequest(null, "kasun", AMOUNT),
                new PaymentRequest(0L, "kasun", AMOUNT),
                new PaymentRequest(1L, null, AMOUNT),
                new PaymentRequest(1L, " ", AMOUNT),
                new PaymentRequest(1L, "x".repeat(101), AMOUNT),
                new PaymentRequest(1L, "kasun", null),
                new PaymentRequest(1L, "kasun", BigDecimal.ZERO),
                new PaymentRequest(1L, "kasun", new BigDecimal("1.001")),
                new PaymentRequest(1L, "kasun", new BigDecimal("1234567890123"))
        );
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void invalidRequestIsRejectedAndNeverSaved(PaymentRequest request) {
        assertThatThrownBy(() -> service.pay(request))
                .isInstanceOfSatisfying(ResponseStatusException.class, e ->
                        assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(payments, never()).save(any());
    }

    @Test
    void sameOrderWithDifferentDetailsIsAConflict() {
        when(payments.findByOrderId(1L)).thenReturn(Optional.of(SAVED));
        PaymentRequest otherAmount = new PaymentRequest(1L, "kasun", BigDecimal.TEN);
        PaymentRequest otherCustomer = new PaymentRequest(1L, "nimali", AMOUNT);

        for (PaymentRequest request : List.of(otherAmount, otherCustomer)) {
            assertThatThrownBy(() -> service.pay(request))
                    .isInstanceOfSatisfying(ResponseStatusException.class, e ->
                            assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        }
    }

    @Test
    void simultaneousRequestReturnsTheFirstPayment() {
        when(payments.findByOrderId(1L)).thenReturn(Optional.empty(), Optional.of(SAVED));
        when(payments.save(any())).thenThrow(new DuplicateKeyException("order_id"));

        assertThat(service.pay(new PaymentRequest(1L, "kasun", AMOUNT))).isEqualTo(SAVED);
    }

    @Test
    void apiProcessesAndListsPayments() throws Exception {
        when(payments.findByOrderId(1L)).thenReturn(Optional.of(SAVED));
        when(payments.findAll(any(org.springframework.data.domain.Sort.class))).thenReturn(List.of(SAVED));
        MockMvc api = MockMvcBuilders.standaloneSetup(new PaymentController(service)).build();

        api.perform(post("/api/payments/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": 1, "customerId": "kasun", "amount": 100.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        api.perform(get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5));
    }
}

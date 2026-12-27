
package com.luxeretail.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private static final BigDecimal CARD_LIMIT =
            new BigDecimal("1000000.00");

    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    public Payment pay(PaymentRequest request) {

        validateRequest(request);

        Payment existing = payments.findByOrderId(request.orderId())
                .orElse(null);

        if (existing != null) {
            return verifyExistingPayment(existing, request);
        }

        return charge(request);
    }

    private Payment charge(PaymentRequest request) {

        boolean approved = request.amount().compareTo(CARD_LIMIT) <= 0;

        Payment payment = new Payment(
                null,
                request.orderId(),
                request.customerId(),
                request.amount(),
                approved ? "SUCCESS" : "FAILED",
                approved ? "Approved" : "Declined: card limit exceeded",
                Instant.now()
        );

        try {
            payment = payments.save(payment);
        } catch (DuplicateKeyException sameOrderAtTheSameMoment) {

            Payment existing = payments.findByOrderId(request.orderId())
                    .orElseThrow(() -> sameOrderAtTheSameMoment);

            return verifyExistingPayment(existing, request);
        }

        log.info(
                "Payment {} for order {}: {} (amount {})",
                payment.id(),
                payment.orderId(),
                payment.status(),
                payment.amount()
        );

        return payment;
    }

    private Payment verifyExistingPayment(
            Payment existing,
            PaymentRequest request) {

boolean sameRequest =
        Objects.equals(existing.customerId(), request.customerId())
        && existing.amount().compareTo(request.amount()) == 0;

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order already has a payment with different details"
            );
        }

        return existing;
    }

    private void validateRequest(PaymentRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment request is required"
            );
        }

        if (request.orderId() == null || request.orderId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid order ID is required"
            );
        }

        if (request.customerId() == null
                || request.customerId().isBlank()
                || request.customerId().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid customer ID is required"
            );
        }

        BigDecimal amount = request.amount();

        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A positive payment amount is required"
            );
        }

        if (amount.scale() > 2 || amount.precision() - amount.scale() > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount must fit the supported monetary format"
            );
        }
    }

    public List<Payment> findAll() {
        return payments.findAll(Sort.by("id"));
    }
}

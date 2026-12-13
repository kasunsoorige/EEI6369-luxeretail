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

/**
 * Pretends to be a card payment system (no real money is involved).
 *
 * RULE OF OUR PRETEND BANK:
 *   amount up to 1,000,000  -> SUCCESS
 *   amount above 1,000,000  -> FAILED  ("card limit exceeded")
 * So buying 5 phones (5 x 250,000 = 1,250,000) fails, which lets you see
 * the Order Service give the stock back.
 *
 * NEVER CHARGE TWICE ("idempotency"):
 * If the Order Service asks to pay for order 7 twice (for example because the
 * network was slow and it retried), we return the first payment instead of
 * charging again. One order = one payment.
 * The "payments" table has a UNIQUE constraint on order_id, so the DATABASE
 * guarantees this - even when two copies of this service get the same order
 * at the same moment.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final BigDecimal CARD_LIMIT = new BigDecimal("1000000.00");

    private final PaymentRepository payments;

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    public Payment pay(PaymentRequest request) {
        if (request.orderId() == null || request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "orderId and a positive amount are required");
        }
        // Already paid for this order? Return the old receipt instead of charging again.
        return payments.findByOrderId(request.orderId())
                .orElseGet(() -> charge(request));
    }

    private Payment charge(PaymentRequest request) {
        boolean approved = request.amount().compareTo(CARD_LIMIT) <= 0;
        Payment payment = new Payment(
                null,                       // the database picks the id
                request.orderId(),
                request.customerId(),
                request.amount(),
                approved ? "SUCCESS" : "FAILED",
                approved ? "Approved" : "Declined: card limit exceeded",
                Instant.now());
        try {
            payment = payments.save(payment);
        } catch (DuplicateKeyException sameOrderAtTheSameMoment) {
            // Another request for this order won the race - return its payment
            return payments.findByOrderId(request.orderId()).orElseThrow();
        }

        log.info("Payment {} for order {}: {} (amount {})",
                payment.id(), payment.orderId(), payment.status(), payment.amount());
        return payment;
    }

    public List<Payment> findAll() {
        return payments.findAll(Sort.by("id"));
    }
}

package com.luxeretail.payment;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 *   POST /api/payments/process -> take a payment (called by the Order Service)
 *   GET  /api/payments         -> list all payments (the web page shows this)
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/process")
    public Payment process(@RequestBody PaymentRequest request) {
        return paymentService.pay(request);
    }

    @GetMapping
    public List<Payment> getAll() {
        return paymentService.findAll();
    }
}

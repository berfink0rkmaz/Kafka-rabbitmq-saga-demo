package com.example.payment.web;

import com.example.payment.domain.PaymentStatus;
import com.example.payment.repository.PaymentRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public record PaymentView(UUID orderId, BigDecimal amount, PaymentStatus status, String failureReason) {
    }

    @GetMapping
    public List<PaymentView> all() {
        return paymentRepository.findAll().stream()
                .map(p -> new PaymentView(p.getOrderId(), p.getAmount(), p.getStatus(), p.getFailureReason()))
                .toList();
    }
}

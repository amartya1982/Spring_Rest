package com.example.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for user={} amount={} currency={}", request.userId, request.amount, request.currency);
        // simple stub implementation
        PaymentResponse resp = new PaymentResponse("OK", "tx-" + System.currentTimeMillis());
        log.info("Payment processed: {} -> {}", request.userId, resp.transactionId);
        return resp;
    }

    public static class PaymentRequest {
        public final String userId;
        public final BigDecimal amount;
        public final String currency;

        public PaymentRequest(String userId, BigDecimal amount, String currency) {
            this.userId = userId;
            this.amount = amount;
            this.currency = currency;
        }
    }

    public static class PaymentResponse {
        public final String status;
        public final String transactionId;

        public PaymentResponse(String status, String transactionId) {
            this.status = status;
            this.transactionId = transactionId;
        }
    }
}


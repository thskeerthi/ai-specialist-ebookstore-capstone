package com.ebookstore.payment;

import com.ebookstore.payment.dto.PaymentResult;
import com.ebookstore.order.PaymentMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Mock payment service — always active for the capstone project.
 *
 * <p>Always returns SUCCESS unless {@code app.payment.simulate-failure=true}
 * in {@code application.yml}, which allows testing of payment failure paths
 * without a real gateway (design §6.5, §9 assumption 1).
 */
@Primary
@Service
public class MockPaymentService implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentService.class);

    private final boolean simulateFailure;

    public MockPaymentService(
            @Value("${app.payment.simulate-failure:false}") boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }

    @Override
    public PaymentResult charge(UUID orderId, BigDecimal amount, PaymentMethod method) {
        if (simulateFailure) {
            log.warn("MockPaymentService: simulating charge failure for order {}", orderId);
            return PaymentResult.failure("Simulated payment failure");
        }
        String ref = "MOCK-TXN-" + UUID.randomUUID();
        log.debug("MockPaymentService: charge {} {} for order {} → {}", amount, method, orderId, ref);
        return PaymentResult.success(ref);
    }

    @Override
    public PaymentResult refund(UUID orderId, BigDecimal amount) {
        if (simulateFailure) {
            log.warn("MockPaymentService: simulating refund failure for order {}", orderId);
            return PaymentResult.failure("Simulated refund failure");
        }
        String ref = "MOCK-REF-" + UUID.randomUUID();
        log.debug("MockPaymentService: refund {} for order {} → {}", amount, orderId, ref);
        return PaymentResult.success(ref);
    }
}

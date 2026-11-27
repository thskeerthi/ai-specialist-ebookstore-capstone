package com.ebookstore.payment;

import com.ebookstore.order.PaymentMethod;
import com.ebookstore.payment.dto.PaymentResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link MockPaymentService}.
 */
class MockPaymentServiceTest {

    @Test
    void charge_returnsSuccess_withMockTxnReference() {
        MockPaymentService service = new MockPaymentService(false);
        PaymentResult result = service.charge(UUID.randomUUID(), new BigDecimal("49.99"), PaymentMethod.CREDIT_CARD);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getGatewayReference()).startsWith("MOCK-TXN-");
        assertThat(result.getFailureReason()).isNull();
    }

    @Test
    void charge_simulateFailure_returnsFailure() {
        MockPaymentService service = new MockPaymentService(true);
        PaymentResult result = service.charge(UUID.randomUUID(), new BigDecimal("49.99"), PaymentMethod.DEBIT_CARD);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getGatewayReference()).isNull();
        assertThat(result.getFailureReason()).isNotBlank();
    }

    @Test
    void refund_returnsSuccess_withMockRefReference() {
        MockPaymentService service = new MockPaymentService(false);
        PaymentResult result = service.refund(UUID.randomUUID(), new BigDecimal("20.00"));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getGatewayReference()).startsWith("MOCK-REF-");
    }

    @Test
    void refund_simulateFailure_returnsFailure() {
        MockPaymentService service = new MockPaymentService(true);
        PaymentResult result = service.refund(UUID.randomUUID(), new BigDecimal("20.00"));

        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    void charge_eachCall_returnsDifferentReference() {
        MockPaymentService service = new MockPaymentService(false);
        UUID orderId = UUID.randomUUID();
        PaymentResult r1 = service.charge(orderId, BigDecimal.TEN, PaymentMethod.CREDIT_CARD);
        PaymentResult r2 = service.charge(orderId, BigDecimal.TEN, PaymentMethod.CREDIT_CARD);
        assertThat(r1.getGatewayReference()).isNotEqualTo(r2.getGatewayReference());
    }
}

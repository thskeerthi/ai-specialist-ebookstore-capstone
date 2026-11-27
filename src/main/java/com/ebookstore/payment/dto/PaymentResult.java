package com.ebookstore.payment.dto;

/**
 * Value object returned by {@link com.ebookstore.payment.PaymentService}
 * for both charge and refund operations.
 */
public class PaymentResult {

    private final boolean success;
    private final String  gatewayReference;
    private final String  failureReason;

    private PaymentResult(boolean success, String gatewayReference, String failureReason) {
        this.success          = success;
        this.gatewayReference = gatewayReference;
        this.failureReason    = failureReason;
    }

    public static PaymentResult success(String gatewayReference) {
        return new PaymentResult(true, gatewayReference, null);
    }

    public static PaymentResult failure(String reason) {
        return new PaymentResult(false, null, reason);
    }

    public boolean isSuccess()           { return success; }
    public String getGatewayReference()  { return gatewayReference; }
    public String getFailureReason()     { return failureReason; }
}

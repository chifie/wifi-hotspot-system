package com.chifie.hotspot.payment;

/** What the provider told us about a payment, in our own format. */
public record PaymentResult(String providerRef, String transactionId, int amountTzs, boolean success) {
}

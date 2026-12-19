package com.chifie.hotspot.payment;

/** Must match the CHECK constraint on payments.status. */
public enum PaymentStatus {
	PENDING, SUCCESS, FAILED, EXPIRED
}

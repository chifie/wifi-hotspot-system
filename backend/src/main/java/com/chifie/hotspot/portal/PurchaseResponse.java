package com.chifie.hotspot.portal;

import java.time.Instant;

import com.chifie.hotspot.payment.Payment;
import com.chifie.hotspot.payment.PaymentStatus;
import com.chifie.hotspot.session.SessionStatus;
import com.chifie.hotspot.session.WifiSession;

/**
 * Public endpoint, so the phone number and MAC are deliberately left out.
 * sessionStatus and expiresAt are empty until the payment succeeds.
 */
public record PurchaseResponse(Long id, PaymentStatus status, String packageName, int amountTzs,
		SessionStatus sessionStatus, Instant expiresAt) {

	static PurchaseResponse from(Payment payment) {
		WifiSession session = payment.getSession();
		return new PurchaseResponse(payment.getId(), payment.getStatus(),
				payment.getWifiPackage().getName(), payment.getAmountTzs(),
				(session != null) ? session.getStatus() : null,
				(session != null) ? session.getExpiresAt() : null);
	}

}

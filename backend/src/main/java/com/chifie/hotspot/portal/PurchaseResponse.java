package com.chifie.hotspot.portal;

import com.chifie.hotspot.payment.Payment;
import com.chifie.hotspot.payment.PaymentStatus;

/** Public endpoint, so the phone number and MAC are deliberately left out. */
public record PurchaseResponse(Long id, PaymentStatus status, String packageName, int amountTzs) {

	static PurchaseResponse from(Payment payment) {
		return new PurchaseResponse(payment.getId(), payment.getStatus(),
				payment.getWifiPackage().getName(), payment.getAmountTzs());
	}

}

package com.chifie.hotspot.payment;

/** The provider refused the request, so the customer cannot be charged. */
public class PaymentProviderException extends RuntimeException {

	public PaymentProviderException(String message) {
		super(message);
	}

}

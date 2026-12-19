package com.chifie.hotspot.payment;

/**
 * Hides the mobile-money company from the rest of the code, so moving from the
 * mock to a real one means adding one class and changing PAYMENT_PROVIDER.
 */
public interface PaymentProvider {

	/** Short name saved in payments.provider. */
	String name();

	/**
	 * Asks the provider to show the payment prompt on the customer's phone.
	 * @return the provider's own reference for this request
	 * @throws PaymentProviderException only when no prompt was sent
	 */
	String initiate(Long paymentId, String phone, int amountTzs);

}

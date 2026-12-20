package com.chifie.hotspot.payment;

import java.util.Optional;

import org.springframework.http.HttpHeaders;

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

	/**
	 * Checks that a webhook really came from the provider, then reads it.
	 * @throws InvalidSignatureException when the signature is missing or wrong
	 * @throws MalformedWebhookException when the content cannot be understood
	 */
	PaymentResult verifyWebhook(byte[] body, HttpHeaders headers);

	/**
	 * Asks the provider what happened to a payment, for when no webhook arrived.
	 * @return the final result, or empty while the customer has not answered yet
	 */
	Optional<PaymentResult> checkStatus(String providerRef);

}

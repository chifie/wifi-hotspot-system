package com.chifie.hotspot.payment;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Local development only: pretends the customer approved (or refused) the prompt.
 * It exists only while PAYMENT_PROVIDER=mock, so never use the mock on a public server.
 */
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.payment-provider", havingValue = "mock")
public class DevPaymentController {

	private final PaymentRepository payments;
	private final PaymentConfirmationService confirmations;

	@PostMapping("/api/dev/payments/{id}/confirm")
	public ConfirmResponse confirm(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean success) {
		Payment payment = payments.findById(id)
				.filter(found -> found.getProviderRef() != null)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
		PaymentResult result = new PaymentResult(payment.getProviderRef(), "DEV-" + UUID.randomUUID(),
				payment.getAmountTzs(), success);
		PaymentStatus status = confirmations.apply(payment.getProvider(), result);
		String transactionId = payments.findById(id).map(Payment::getTransactionId).orElse(null);
		return new ConfirmResponse(id, status, transactionId);
	}

	public record ConfirmResponse(Long id, PaymentStatus status, String transactionId) {
	}

}

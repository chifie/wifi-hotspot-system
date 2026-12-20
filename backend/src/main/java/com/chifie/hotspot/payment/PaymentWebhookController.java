package com.chifie.hotspot.payment;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
public class PaymentWebhookController {

	private final PaymentProvider provider;
	private final PaymentConfirmationService confirmations;

	/** The body stays as raw bytes because the signature covers those exact bytes. */
	@PostMapping("/api/payments/webhook/{providerName}")
	public void receive(@PathVariable String providerName, @RequestHeader HttpHeaders headers,
			@RequestBody byte[] body) {
		if (!provider.name().equals(providerName)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown provider");
		}
		confirmations.apply(providerName, provider.verifyWebhook(body, headers));
	}

}

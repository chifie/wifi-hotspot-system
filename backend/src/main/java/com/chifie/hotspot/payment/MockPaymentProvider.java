package com.chifie.hotspot.payment;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/** Pretend provider for local development: no real prompt and no real money. */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment-provider", havingValue = "mock")
public class MockPaymentProvider implements PaymentProvider {

	static final String SIGNATURE_HEADER = "X-Signature";

	private final JsonMapper json;
	private final byte[] secret;

	public MockPaymentProvider(JsonMapper json, @Value("${app.payment-webhook-secret}") String secret) {
		this.json = json;
		this.secret = secret.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public String name() {
		return "mock";
	}

	@Override
	public String initiate(Long paymentId, String phone, int amountTzs) {
		log.info("MOCK push for payment {}: TZS {}", paymentId, amountTzs);
		return "MOCK-" + UUID.randomUUID();
	}

	@Override
	public PaymentResult verifyWebhook(byte[] body, HttpHeaders headers) {
		// The signature is checked before the content is even parsed.
		String received = headers.getFirst(SIGNATURE_HEADER);
		if (received == null || !MessageDigest.isEqual(
				sign(body).getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8))) {
			throw new InvalidSignatureException();
		}

		Notification notification = parse(body);
		if (notification == null || notification.reference() == null || notification.amountTzs() == null
				|| notification.status() == null) {
			throw new MalformedWebhookException("Missing field");
		}
		boolean success = switch (notification.status()) {
			case "SUCCESS" -> true;
			case "FAILED" -> false;
			default -> throw new MalformedWebhookException("Unknown status");
		};
		if (success && (notification.transactionId() == null || notification.transactionId().isBlank())) {
			throw new MalformedWebhookException("Missing transactionId");
		}
		return new PaymentResult(notification.reference(), notification.transactionId(),
				notification.amountTzs(), success);
	}

	/** The pretend customer never answers; use the dev confirm endpoint to answer for them. */
	@Override
	public Optional<PaymentResult> checkStatus(String providerRef) {
		return Optional.empty();
	}

	/** HMAC-SHA256 as lower-case hex: only someone who knows the secret can produce it. */
	String sign(byte[] body) {
		try {
			Mac hmac = Mac.getInstance("HmacSHA256");
			hmac.init(new SecretKeySpec(secret, "HmacSHA256"));
			return HexFormat.of().formatHex(hmac.doFinal(body));
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private Notification parse(byte[] body) {
		try {
			return json.readValue(body, Notification.class);
		}
		catch (JacksonException ex) {
			throw new MalformedWebhookException("Invalid JSON");
		}
	}

	private record Notification(String reference, String transactionId, Integer amountTzs, String status) {
	}

}

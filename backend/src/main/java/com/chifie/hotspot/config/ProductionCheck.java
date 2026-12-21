package com.chifie.hotspot.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Refuses to start a public server (SPRING_PROFILES_ACTIVE=prod) that still uses
 * the development secrets, or the mock provider that confirms payments for free.
 */
@Component
@Profile("prod")
public class ProductionCheck {

	public ProductionCheck(@Value("${app.jwt-secret}") String jwtSecret,
			@Value("${app.gateway-api-key}") String gatewayKey,
			@Value("${app.payment-webhook-secret}") String webhookSecret,
			@Value("${app.payment-provider}") String provider) {
		for (String secret : List.of(jwtSecret, gatewayKey, webhookSecret)) {
			if (secret.startsWith("dev_") || secret.startsWith("change_me") || secret.length() < 32) {
				throw new IllegalStateException("Set JWT_SECRET, GATEWAY_API_KEY and PAYMENT_WEBHOOK_SECRET"
						+ " to random values of at least 32 characters");
			}
		}
		if (provider.equals("mock")) {
			throw new IllegalStateException("PAYMENT_PROVIDER=mock is not allowed in production");
		}
	}

}

package com.chifie.hotspot.payment;

import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Pretend provider for local development: no real prompt and no real money. */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.payment-provider", havingValue = "mock")
public class MockPaymentProvider implements PaymentProvider {

	@Override
	public String name() {
		return "mock";
	}

	@Override
	public String initiate(Long paymentId, String phone, int amountTzs) {
		log.info("MOCK push for payment {}: TZS {}", paymentId, amountTzs);
		return "MOCK-" + UUID.randomUUID();
	}

}

package com.chifie.hotspot.payment;

import java.time.Duration;
import java.time.Instant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Finishes payments whose webhook never arrived. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingPaymentJob {

	static final Duration ASK_PROVIDER_AFTER = Duration.ofMinutes(2);
	static final Duration EXPIRE_AFTER = Duration.ofMinutes(10);

	private final PaymentRepository payments;
	private final PaymentProvider provider;
	private final PaymentConfirmationService confirmations;

	@Scheduled(fixedDelayString = "${app.payment-check-interval}")
	public void checkPendingPayments() {
		Instant now = Instant.now();
		for (Payment payment : payments.findTop100ByStatusAndProviderAndCreatedAtBeforeOrderByCreatedAt(
				PaymentStatus.PENDING, provider.name(), now.minus(ASK_PROVIDER_AFTER))) {
			try {
				check(payment, now);
			}
			catch (RuntimeException ex) {
				// Not expired: the customer may have paid. One failure must not stop the others.
				log.warn("Could not check payment {}, will try again: {}", payment.getId(), ex.toString());
			}
		}
	}

	private void check(Payment payment, Instant now) {
		// No reference means we stopped before the provider answered, so there is nothing to ask about.
		if (payment.getProviderRef() != null) {
			provider.checkStatus(payment.getProviderRef())
					.ifPresent(result -> confirmations.apply(payment.getProvider(), result));
		}
		if (payment.getCreatedAt().isBefore(now.minus(EXPIRE_AFTER))) {
			confirmations.expireIfPending(payment.getId());
		}
	}

}

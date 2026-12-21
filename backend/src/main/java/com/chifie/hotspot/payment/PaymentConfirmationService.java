package com.chifie.hotspot.payment;

import com.chifie.hotspot.session.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentConfirmationService {

	private final PaymentRepository payments;
	private final SessionService sessions;

	/**
	 * Applies a verified result once. The row is locked, so if the same webhook
	 * arrives twice at the same moment the second waits, then sees it is done.
	 */
	@Transactional
	public PaymentStatus apply(String provider, PaymentResult result) {
		// 404 makes the provider retry, in case it was faster than our own save.
		Payment payment = payments.findByProviderAndProviderRef(provider, result.providerRef())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

		if (payment.getStatus() != PaymentStatus.PENDING) {
			if (result.success() && payment.getStatus() != PaymentStatus.SUCCESS) {
				log.warn("REVIEW: payment {} is {} but the provider reports success", payment.getId(),
						payment.getStatus());
			}
			return payment.getStatus();
		}
		if (!result.success()) {
			payment.fail(null);
			return payment.getStatus();
		}
		if (payments.existsByTransactionId(result.transactionId())) {
			log.warn("REVIEW: payment {} reported with a transaction ID that is already used", payment.getId());
			return payment.getStatus();
		}
		if (result.amountTzs() != payment.getAmountTzs()) {
			log.warn("REVIEW: payment {} expected TZS {} but got TZS {}", payment.getId(),
					payment.getAmountTzs(), result.amountTzs());
			payment.fail(result.transactionId());
			return payment.getStatus();
		}
		payment.confirm(result.transactionId());
		sessions.activate(payment);
		log.info("Payment {} confirmed", payment.getId());
		return payment.getStatus();
	}

	/** Checks the status again under the lock, in case a webhook has just confirmed it. */
	@Transactional
	public void expireIfPending(Long paymentId) {
		payments.findLockedById(paymentId)
				.filter(payment -> payment.getStatus() == PaymentStatus.PENDING)
				.ifPresent(payment -> {
					payment.expire();
					log.info("Payment {} expired", paymentId);
				});
	}

}

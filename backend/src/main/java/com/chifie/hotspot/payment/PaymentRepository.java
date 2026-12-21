package com.chifie.hotspot.payment;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	/** Loads the payment with its package and session in one query. */
	@EntityGraph(attributePaths = { "wifiPackage", "session" })
	Optional<Payment> findWithWifiPackageById(Long id);

	/** Locks the row (SELECT ... FOR UPDATE) until the transaction ends. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Payment> findByProviderAndProviderRef(String provider, String providerRef);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT p FROM Payment p WHERE p.id = :id")
	Optional<Payment> findLockedById(Long id);

	List<Payment> findTop100ByStatusAndProviderAndCreatedAtBeforeOrderByCreatedAt(PaymentStatus status,
			String provider, Instant createdBefore);

	Optional<Payment> findByTransactionIdAndStatus(String transactionId, PaymentStatus status);

	boolean existsByTransactionId(String transactionId);

}

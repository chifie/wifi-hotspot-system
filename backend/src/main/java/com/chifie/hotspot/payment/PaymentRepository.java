package com.chifie.hotspot.payment;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	/** Loads the payment and its package in one query. */
	@EntityGraph(attributePaths = "wifiPackage")
	Optional<Payment> findWithWifiPackageById(Long id);

	/** Locks the row (SELECT ... FOR UPDATE) until the transaction ends. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Payment> findByProviderAndProviderRef(String provider, String providerRef);

	boolean existsByTransactionId(String transactionId);

}

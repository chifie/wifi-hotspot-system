package com.chifie.hotspot.payment;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

	/** Loads the payment and its package in one query. */
	@EntityGraph(attributePaths = "wifiPackage")
	Optional<Payment> findWithWifiPackageById(Long id);

}

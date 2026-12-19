package com.chifie.hotspot.customer;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

	Optional<Customer> findByPhone(String phone);

	/** ON CONFLICT keeps this safe when two requests arrive with the same new phone. */
	@Modifying
	@Query(value = "INSERT INTO customers (phone) VALUES (:phone) ON CONFLICT (phone) DO NOTHING",
			nativeQuery = true)
	void insertIfMissing(String phone);

}

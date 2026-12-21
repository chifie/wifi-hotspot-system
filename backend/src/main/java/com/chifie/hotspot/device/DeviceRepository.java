package com.chifie.hotspot.device;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DeviceRepository extends JpaRepository<Device, Long> {

	Optional<Device> findByMac(String mac);

	@Modifying
	@Query(value = "INSERT INTO devices (mac) VALUES (:mac) ON CONFLICT (mac) DO NOTHING", nativeQuery = true)
	void insertIfMissing(String mac);

	/** Adds a new device, or updates last_seen when the MAC is already known. */
	@Modifying
	@Query(value = "INSERT INTO devices (mac) VALUES (:mac) ON CONFLICT (mac) DO UPDATE SET last_seen = now()",
			nativeQuery = true)
	void recordSeen(String mac);

}

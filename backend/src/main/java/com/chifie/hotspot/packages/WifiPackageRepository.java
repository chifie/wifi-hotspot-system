package com.chifie.hotspot.packages;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiPackageRepository extends JpaRepository<WifiPackage, Long> {

	/** Spring Data builds the SQL from this name: WHERE active = true ORDER BY duration_minutes. */
	List<WifiPackage> findByActiveTrueOrderByDurationMinutesAsc();

}

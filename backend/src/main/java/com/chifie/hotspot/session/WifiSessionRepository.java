package com.chifie.hotspot.session;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WifiSessionRepository extends JpaRepository<WifiSession, Long> {

	@EntityGraph(attributePaths = "device")
	Optional<WifiSession> findByDeviceMacAndStatus(String mac, SessionStatus status);

	@EntityGraph(attributePaths = "device")
	List<WifiSession> findByStatusAndExpiresAtLessThanEqual(SessionStatus status, Instant time);

	@EntityGraph(attributePaths = "device")
	List<WifiSession> findByStatusAndExpiresAtAfter(SessionStatus status, Instant time);

}

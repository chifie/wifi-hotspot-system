package com.chifie.hotspot.gateway;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GatewayCommandRepository extends JpaRepository<GatewayCommand, Long> {

	/** Oldest first, so an AUTH and a later DEAUTH run in the right order. */
	List<GatewayCommand> findTop50ByStatusOrderById(GatewayCommand.Status status);

	boolean existsByMacAndStatus(String mac, GatewayCommand.Status status);

}

package com.chifie.hotspot.gateway;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Used only by the agent on the router, which must send the X-Api-Key header. */
@RestController
@RequestMapping("/api/gateway")
@RequiredArgsConstructor
public class GatewayController {

	private final GatewayService gateway;

	@GetMapping("/commands")
	public List<GatewayService.CommandResponse> commands() {
		gateway.checkIn();
		return gateway.pull();
	}

	@PostMapping("/commands/{id}/ack")
	public void acknowledge(@PathVariable Long id, @Valid @RequestBody AckRequest request) {
		gateway.acknowledge(id, request.status() == AckStatus.DONE);
	}

	@PostMapping("/clients")
	public void clients(@Valid @RequestBody ClientsRequest request) {
		gateway.report(request.clients());
	}

	@GetMapping("/active-sessions")
	public List<GatewayService.ActiveSessionResponse> activeSessions() {
		return gateway.activeSessions();
	}

	public enum AckStatus {
		DONE, FAILED
	}

	public record AckRequest(@NotNull AckStatus status) {
	}

	public record ClientsRequest(@NotNull @Size(max = 500) List<@NotNull @Valid ClientReport> clients) {
	}

}

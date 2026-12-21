package com.chifie.hotspot.portal;

import java.time.Duration;
import java.time.Instant;

import com.chifie.hotspot.customer.PhoneNumber;
import com.chifie.hotspot.device.MacAddress;
import com.chifie.hotspot.session.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal")
@RequiredArgsConstructor
public class PortalSessionController {

	private final SessionService sessions;
	private final PortalLimits limits;

	/** Does this device have internet time left? */
	@GetMapping("/status")
	public StatusResponse status(@RequestParam @Pattern(regexp = MacAddress.PATTERN) String mac) {
		return statusOf(MacAddress.normalise(mac));
	}

	/** "I already paid": for phones that come back with a different MAC address. */
	@PostMapping("/restore")
	public StatusResponse restore(@Valid @RequestBody RestoreRequest request, HttpServletRequest http) {
		String mac = MacAddress.normalise(request.mac());
		String phone = PhoneNumber.normalise(request.phone());
		limits.checkRestore(http.getRemoteAddr(), mac, phone);
		sessions.restore(mac, phone, request.transactionId().strip());
		return statusOf(mac);
	}

	private StatusResponse statusOf(String mac) {
		return sessions.runningUntil(mac)
				.map(end -> new StatusResponse(true, end, Math.max(0, Duration.between(Instant.now(), end).toSeconds())))
				.orElseGet(() -> new StatusResponse(false, null, 0));
	}

	public record StatusResponse(boolean active, Instant expiresAt, long remainingSeconds) {
	}

	public record RestoreRequest(
			@NotNull @Pattern(regexp = MacAddress.PATTERN) String mac,
			@NotNull @Pattern(regexp = PhoneNumber.PATTERN) String phone,
			@NotBlank @Size(max = 100) String transactionId) {
	}

}

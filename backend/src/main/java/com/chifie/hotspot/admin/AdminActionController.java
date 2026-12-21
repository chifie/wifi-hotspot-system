package com.chifie.hotspot.admin;

import java.util.List;

import com.chifie.hotspot.device.MacAddress;
import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import com.chifie.hotspot.session.SessionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Everything the admin can change. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminActionController {

	private final SessionService sessions;
	private final WifiPackageRepository packages;

	@PostMapping("/sessions/{id}/revoke")
	public void revoke(@PathVariable Long id) {
		sessions.revoke(id);
	}

	@PostMapping("/sessions/grant")
	public GrantResponse grant(@Valid @RequestBody GrantRequest request) {
		return new GrantResponse(sessions.grant(MacAddress.normalise(request.mac()), request.minutes()));
	}

	@PatchMapping("/devices/{id}")
	public void updateDevice(@PathVariable Long id, @Valid @RequestBody DeviceRequest request) {
		sessions.setBlocked(id, request.blocked());
	}

	@GetMapping("/packages")
	public List<WifiPackage> packages() {
		return packages.findAll(Sort.by("durationMinutes"));
	}

	/** Old payments keep the price they were made with. */
	@PutMapping("/packages/{id}")
	public WifiPackage updatePackage(@PathVariable Long id, @Valid @RequestBody PackageRequest request) {
		WifiPackage wifiPackage = packages.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found"));
		wifiPackage.update(request.name().strip(), request.durationMinutes(), request.priceTzs(), request.active());
		try {
			return packages.saveAndFlush(wifiPackage);
		}
		catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Another package already has this name");
		}
	}

	public record GrantRequest(@NotNull @Pattern(regexp = MacAddress.PATTERN) String mac,
			@NotNull @Min(1) @Max(43_200) Integer minutes) {
	}

	public record GrantResponse(Long sessionId) {
	}

	public record DeviceRequest(@NotNull Boolean blocked) {
	}

	public record PackageRequest(@NotBlank @Size(max = 50) String name,
			@NotNull @Min(1) @Max(43_200) Integer durationMinutes,
			@NotNull @Min(0) @Max(1_000_000) Integer priceTzs,
			@NotNull Boolean active) {
	}

}

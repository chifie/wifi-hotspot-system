package com.chifie.hotspot.portal;

import java.util.List;

import com.chifie.hotspot.packages.WifiPackageRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal/packages")
@RequiredArgsConstructor
public class PortalPackageController {

	private final WifiPackageRepository packages;

	@GetMapping
	public List<PackageResponse> listActive() {
		return packages.findByActiveTrueOrderByDurationMinutesAsc().stream()
				.map(PackageResponse::from)
				.toList();
	}

}

package com.chifie.hotspot.portal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal/purchases")
@RequiredArgsConstructor
public class PurchaseController {

	private final PurchaseService purchases;
	private final PortalLimits limits;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PurchaseResponse start(@Valid @RequestBody PurchaseRequest request, HttpServletRequest http) {
		limits.checkPurchase(http.getRemoteAddr(), request.normalisedMac(), request.normalisedPhone());
		return purchases.start(request);
	}

	@GetMapping("/{id}")
	public PurchaseResponse find(@PathVariable Long id) {
		return purchases.find(id);
	}

}

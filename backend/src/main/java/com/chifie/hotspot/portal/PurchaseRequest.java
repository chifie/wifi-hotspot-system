package com.chifie.hotspot.portal;

import java.util.Locale;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** What the portal sends when the customer presses Pay. */
public record PurchaseRequest(
		@NotNull @Pattern(regexp = "([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}") String mac,
		@NotNull Long packageId,
		@NotNull @Pattern(regexp = "(\\+?255|0)[67][0-9]{8}") String phone) {

	/** aa-bb-cc-dd-ee-ff becomes AA:BB:CC:DD:EE:FF. */
	String normalisedMac() {
		return mac.replace('-', ':').toUpperCase(Locale.ROOT);
	}

	/** 0712345678 and +255712345678 both become 255712345678. */
	String normalisedPhone() {
		return "255" + phone.substring(phone.length() - 9);
	}

}

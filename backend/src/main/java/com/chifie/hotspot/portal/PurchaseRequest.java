package com.chifie.hotspot.portal;

import com.chifie.hotspot.customer.PhoneNumber;
import com.chifie.hotspot.device.MacAddress;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** What the portal sends when the customer presses Pay. */
public record PurchaseRequest(
		@NotNull @Pattern(regexp = MacAddress.PATTERN) String mac,
		@NotNull Long packageId,
		@NotNull @Pattern(regexp = PhoneNumber.PATTERN) String phone) {

	String normalisedMac() {
		return MacAddress.normalise(mac);
	}

	String normalisedPhone() {
		return PhoneNumber.normalise(phone);
	}

}

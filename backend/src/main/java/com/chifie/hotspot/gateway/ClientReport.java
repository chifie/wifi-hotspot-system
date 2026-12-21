package com.chifie.hotspot.gateway;

import com.chifie.hotspot.device.MacAddress;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/** One device the router can see. The byte values are the router's running counters. */
public record ClientReport(
		@NotNull @Pattern(regexp = MacAddress.PATTERN) String mac,
		@NotNull Boolean authenticated,
		@NotNull @PositiveOrZero Long bytesIn,
		@NotNull @PositiveOrZero Long bytesOut) {
}

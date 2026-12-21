package com.chifie.hotspot.device;

import java.util.Locale;

/** One place that decides what a valid MAC address looks like. */
public final class MacAddress {

	public static final String PATTERN = "([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}";

	private MacAddress() {
	}

	/** aa-bb-cc-dd-ee-ff becomes AA:BB:CC:DD:EE:FF. */
	public static String normalise(String mac) {
		return mac.replace('-', ':').toUpperCase(Locale.ROOT);
	}

}

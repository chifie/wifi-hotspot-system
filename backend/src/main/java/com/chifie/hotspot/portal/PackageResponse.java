package com.chifie.hotspot.portal;

import com.chifie.hotspot.packages.WifiPackage;

/** The JSON the portal receives for each package. */
public record PackageResponse(Long id, String name, int durationMinutes, int priceTzs) {

	static PackageResponse from(WifiPackage wifiPackage) {
		return new PackageResponse(wifiPackage.getId(), wifiPackage.getName(),
				wifiPackage.getDurationMinutes(), wifiPackage.getPriceTzs());
	}

}

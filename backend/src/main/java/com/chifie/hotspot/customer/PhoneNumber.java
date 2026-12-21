package com.chifie.hotspot.customer;

/** One place that decides what a valid Tanzanian mobile number looks like. */
public final class PhoneNumber {

	public static final String PATTERN = "(\\+?255|0)[67][0-9]{8}";

	private PhoneNumber() {
	}

	/** 0712345678 and +255712345678 both become 255712345678. */
	public static String normalise(String phone) {
		return "255" + phone.substring(phone.length() - 9);
	}

}

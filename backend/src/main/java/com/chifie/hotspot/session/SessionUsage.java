package com.chifie.hotspot.session;

import org.springframework.stereotype.Component;

/** Lets the gateway add data usage without opening the rest of WifiSession to changes. */
@Component
public class SessionUsage {

	public void add(WifiSession session, long counterIn, long counterOut) {
		session.addUsage(counterIn, counterOut);
	}

}

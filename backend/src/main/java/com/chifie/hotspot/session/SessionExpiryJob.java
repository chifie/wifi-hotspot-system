package com.chifie.hotspot.session;

import lombok.RequiredArgsConstructor;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Ends sessions whose time has run out. */
@Component
@RequiredArgsConstructor
public class SessionExpiryJob {

	private final SessionService sessions;

	@Scheduled(fixedDelayString = "${app.session-expiry-interval}")
	public void expireSessions() {
		sessions.expireDue();
	}

}

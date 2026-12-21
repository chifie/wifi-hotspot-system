package com.chifie.hotspot.session;

/** Must match the CHECK constraint on sessions.status. */
public enum SessionStatus {
	ACTIVE, EXPIRED, REVOKED
}

package com.chifie.hotspot.session;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets only one transaction change sessions at a time, so a payment, the expiry
 * job and the admin can never work on the same session together. Postgres frees
 * the lock when the transaction ends. One hotspot is far too small to notice the wait.
 */
@Component
@RequiredArgsConstructor
public class SessionLock {

	private static final long LOCK_ID = 4201;

	private final JdbcClient jdbc;

	@Transactional(propagation = Propagation.MANDATORY)
	public void acquire() {
		jdbc.sql("SELECT pg_advisory_xact_lock(:id)").param("id", LOCK_ID).query((rs, row) -> true).list();
	}

}

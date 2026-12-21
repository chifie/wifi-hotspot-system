package com.chifie.hotspot.session;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Writes the audit log: what happened to each session, and when. */
@Component
@RequiredArgsConstructor
public class SessionEvents {

	/** Must match the CHECK constraint on session_events.type. */
	public enum Type {
		CREATED, EXTENDED, MOVED, EXPIRED, REVOKED
	}

	private final JdbcClient jdbc;
	private final JsonMapper json;

	void record(WifiSession session, Type type, Map<String, ?> detail) {
		jdbc.sql("INSERT INTO session_events (session_id, type, detail) VALUES (:session, :type, CAST(:detail AS jsonb))")
				.param("session", session.getId())
				.param("type", type.name())
				.param("detail", json.writeValueAsString(detail))
				.update();
	}

}

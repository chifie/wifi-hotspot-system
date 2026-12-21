package com.chifie.hotspot.admin;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.chifie.hotspot.payment.PaymentStatus;
import com.chifie.hotspot.session.SessionStatus;
import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only SQL for the dashboard. Plain SQL is clearer than entities for reports. */
@Repository
@RequiredArgsConstructor
public class AdminQueries {

	/** "Today" means today in Tanzania, wherever the server is. */
	static final ZoneId ZONE = ZoneId.of("Africa/Dar_es_Salaam");

	private final JdbcClient jdbc;

	public record Totals(long activeSessions, long devicesOnline, long totalDevices, long revenueToday,
			long revenueThisMonth) {
	}

	public record DailyRevenue(LocalDate day, long revenueTzs) {
	}

	public record SessionRow(Long id, String mac, String phone, String packageName, String status,
			OffsetDateTime startsAt, OffsetDateTime expiresAt, long bytesIn, long bytesOut) {
	}

	public record DeviceRow(Long id, String mac, String phone, boolean blocked, OffsetDateTime firstSeen,
			OffsetDateTime lastSeen, long totalBytes) {
	}

	public record PaymentRow(Long id, String phone, String mac, String packageName, int amountTzs, String provider,
			String providerRef, String transactionId, String status, OffsetDateTime createdAt,
			OffsetDateTime confirmedAt) {
	}

	public record CommandRow(Long id, String type, String mac, Integer minutes, String status,
			OffsetDateTime createdAt, OffsetDateTime executedAt) {
	}

	/** A device is online when the router reported it in the last two minutes. */
	Totals totals() {
		LocalDate today = LocalDate.now(ZONE);
		return jdbc.sql("""
				SELECT (SELECT count(*) FROM sessions WHERE status = 'ACTIVE' AND expires_at > now()) AS active_sessions,
				       (SELECT count(*) FROM devices WHERE last_seen > now() - interval '2 minutes') AS devices_online,
				       (SELECT count(*) FROM devices) AS total_devices,
				       (SELECT coalesce(sum(amount_tzs), 0) FROM payments
				         WHERE status = 'SUCCESS' AND confirmed_at >= :today) AS revenue_today,
				       (SELECT coalesce(sum(amount_tzs), 0) FROM payments
				         WHERE status = 'SUCCESS' AND confirmed_at >= :month) AS revenue_this_month
				""")
				.param("today", startOf(today))
				.param("month", startOf(today.withDayOfMonth(1)))
				.query(Totals.class).single();
	}

	/** Thirty rows, including days without any sales, so the chart has no gaps. */
	List<DailyRevenue> last30Days() {
		LocalDate today = LocalDate.now(ZONE);
		return jdbc.sql("""
				SELECT d::date AS day, coalesce(sum(p.amount_tzs), 0) AS revenue_tzs
				FROM generate_series(CAST(:first AS timestamp), CAST(:last AS timestamp), interval '1 day') AS d
				LEFT JOIN payments p ON p.status = 'SUCCESS'
				     AND (p.confirmed_at AT TIME ZONE :zone)::date = d::date
				GROUP BY d ORDER BY d
				""")
				.param("first", today.minusDays(29).toString())
				.param("last", today.toString())
				.param("zone", ZONE.getId())
				.query(DailyRevenue.class).list();
	}

	/** Both dates are included. */
	PageResponse<SessionRow> sessions(SessionStatus status, LocalDate from, LocalDate to, int page, int size) {
		StringBuilder where = new StringBuilder(" WHERE TRUE");
		Map<String, Object> params = new HashMap<>();
		if (status != null) {
			where.append(" AND s.status = :status");
			params.put("status", status.name());
		}
		if (from != null) {
			where.append(" AND s.starts_at >= :from");
			params.put("from", startOf(from));
		}
		if (to != null) {
			where.append(" AND s.starts_at < :to");
			params.put("to", startOf(to.plusDays(1)));
		}
		return page(SessionRow.class,
				"SELECT s.id, d.mac, c.phone, k.name AS package_name, s.status, s.starts_at, s.expires_at, s.bytes_in, s.bytes_out",
				"""
				FROM sessions s JOIN devices d ON d.id = s.device_id
				LEFT JOIN payments p ON p.id = s.payment_id
				LEFT JOIN customers c ON c.id = p.customer_id
				LEFT JOIN packages k ON k.id = p.package_id""" + where,
				" ORDER BY s.id DESC", params, page, size);
	}

	PageResponse<DeviceRow> devices(int page, int size) {
		return page(DeviceRow.class, """
				SELECT d.id, d.mac, c.phone, d.blocked, d.first_seen, d.last_seen,
				       (SELECT coalesce(sum(s.bytes_in + s.bytes_out), 0)::bigint FROM sessions s WHERE s.device_id = d.id)
				         AS total_bytes""",
				" FROM devices d LEFT JOIN customers c ON c.id = d.customer_id",
				" ORDER BY d.last_seen DESC, d.id DESC", Map.of(), page, size);
	}

	PageResponse<PaymentRow> payments(PaymentStatus status, int page, int size) {
		return page(PaymentRow.class, """
				SELECT p.id, c.phone, d.mac, k.name AS package_name, p.amount_tzs, p.provider, p.provider_ref,
				       p.transaction_id, p.status, p.created_at, p.confirmed_at""",
				"""
				FROM payments p JOIN customers c ON c.id = p.customer_id
				JOIN devices d ON d.id = p.device_id
				JOIN packages k ON k.id = p.package_id""" + (status != null ? " WHERE p.status = :status" : ""),
				" ORDER BY p.id DESC", status != null ? Map.of("status", status.name()) : Map.of(), page, size);
	}

	List<CommandRow> latestCommands() {
		return jdbc.sql("""
				SELECT id, type, mac, minutes, status, created_at, executed_at
				FROM gateway_commands ORDER BY id DESC LIMIT 50""").query(CommandRow.class).list();
	}

	long queuedCommands() {
		return jdbc.sql("SELECT count(*) FROM gateway_commands WHERE status = 'QUEUED'").query(Long.class).single();
	}

	/** The SQL pieces are fixed text from this class; everything typed by a user goes in params. */
	private <T> PageResponse<T> page(Class<T> type, String select, String from, String orderBy,
			Map<String, ?> params, int page, int size) {
		long total = jdbc.sql("SELECT count(*) " + from).params(params).query(Long.class).single();
		List<T> items = jdbc.sql(select + " " + from + orderBy + " LIMIT :limit OFFSET :offset")
				.params(params).param("limit", size).param("offset", (long) page * size)
				.query(type).list();
		return new PageResponse<>(items, page, size, total);
	}

	private static OffsetDateTime startOf(LocalDate day) {
		return day.atStartOfDay(ZONE).toOffsetDateTime();
	}

}

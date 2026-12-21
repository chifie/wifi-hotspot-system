package com.chifie.hotspot.session;

import java.time.Duration;
import java.time.Instant;

import com.chifie.hotspot.device.Device;
import com.chifie.hotspot.payment.Payment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Internet time for one device. Only {@link SessionService} may change it. */
@Entity
@Table(name = "sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WifiSession {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** The payment that opened the session; empty for free time given by the admin. */
	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "payment_id")
	private Payment payment;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "device_id")
	private Device device;

	@Column(nullable = false)
	private Instant startsAt;

	@Column(nullable = false)
	private Instant expiresAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private SessionStatus status;

	@Column(nullable = false)
	private long bytesIn;

	@Column(nullable = false)
	private long bytesOut;

	@Column(nullable = false)
	private long lastCounterIn;

	@Column(nullable = false)
	private long lastCounterOut;

	WifiSession(Payment payment, Device device, Instant startsAt, Instant expiresAt) {
		this.payment = payment;
		this.device = device;
		this.startsAt = startsAt;
		this.expiresAt = expiresAt;
		this.status = SessionStatus.ACTIVE;
	}

	public boolean isRunningAt(Instant now) {
		return status == SessionStatus.ACTIVE && expiresAt.isAfter(now);
	}

	/** Rounded up, so the router never cuts a customer off early. */
	public int minutesLeft(Instant now) {
		long seconds = Math.max(0, Duration.between(now, expiresAt).toSeconds());
		return (int) Math.max(1, Math.ceilDiv(seconds, 60));
	}

	void extend(int minutes) {
		this.expiresAt = expiresAt.plus(Duration.ofMinutes(minutes));
	}

	void end(SessionStatus finalStatus) {
		this.status = finalStatus;
	}

	void moveTo(Device newDevice) {
		this.device = newDevice;
		this.lastCounterIn = 0;
		this.lastCounterOut = 0;
	}

	/** A counter lower than last time means the router restarted it from zero. */
	void addUsage(long counterIn, long counterOut) {
		this.bytesIn += (counterIn >= lastCounterIn) ? counterIn - lastCounterIn : counterIn;
		this.bytesOut += (counterOut >= lastCounterOut) ? counterOut - lastCounterOut : counterOut;
		this.lastCounterIn = counterIn;
		this.lastCounterOut = counterOut;
	}

}

package com.chifie.hotspot.session;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.chifie.hotspot.device.Device;
import com.chifie.hotspot.device.DeviceRepository;
import com.chifie.hotspot.gateway.GatewayCommand;
import com.chifie.hotspot.gateway.GatewayCommandRepository;
import com.chifie.hotspot.payment.Payment;
import com.chifie.hotspot.payment.PaymentRepository;
import com.chifie.hotspot.payment.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Every rule about who has internet time. All changes to sessions go through here. */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

	private final SessionLock lock;
	private final SessionEvents events;
	private final WifiSessionRepository sessions;
	private final DeviceRepository devices;
	private final PaymentRepository payments;
	private final GatewayCommandRepository commands;

	/** Runs in the same transaction that marks the payment SUCCESS: both happen, or neither. */
	@Transactional
	public void activate(Payment payment) {
		lock.acquire();
		Device device = payment.getDevice();
		device.linkTo(payment.getCustomer());
		payment.assignTo(addTime(device, payment.getWifiPackage().getDurationMinutes(), payment));
	}

	/** Free time from the admin. */
	@Transactional
	public Long grant(String mac, int minutes) {
		lock.acquire();
		devices.insertIfMissing(mac);
		return addTime(devices.findByMac(mac).orElseThrow(), minutes, null).getId();
	}

	@Transactional
	public void revoke(Long sessionId) {
		lock.acquire();
		WifiSession session = sessions.findById(sessionId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
		if (session.getStatus() != SessionStatus.ACTIVE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Session has already ended");
		}
		end(session, SessionStatus.REVOKED);
	}

	@Transactional
	public int expireDue() {
		lock.acquire();
		var due = sessions.findByStatusAndExpiresAtLessThanEqual(SessionStatus.ACTIVE, Instant.now());
		due.forEach(session -> end(session, SessionStatus.EXPIRED));
		return due.size();
	}

	/** "I already paid": moves the session to the phone's new MAC address. */
	@Transactional
	public void restore(String newMac, String phone, String transactionId) {
		lock.acquire();
		Instant now = Instant.now();
		// The same answer for every mismatch, so nobody can test which numbers have paid.
		WifiSession session = payments.findByTransactionIdAndStatus(transactionId, PaymentStatus.SUCCESS)
				.filter(payment -> payment.getCustomer().getPhone().equals(phone))
				.map(Payment::getSession)
				.filter(found -> found.isRunningAt(now))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No active session found"));

		devices.recordSeen(newMac);
		Device newDevice = devices.findByMac(newMac).orElseThrow();
		Device oldDevice = session.getDevice();
		if (newDevice.isBlocked() || oldDevice.isBlocked()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Device is blocked");
		}
		if (!newDevice.getId().equals(oldDevice.getId())) {
			Optional<WifiSession> existing = sessions.findByDeviceMacAndStatus(newMac, SessionStatus.ACTIVE);
			if (existing.filter(other -> other.isRunningAt(now)).isPresent()) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "This device already has an active session");
			}
			existing.ifPresent(finished -> end(finished, SessionStatus.EXPIRED));
			sessions.flush();

			session.moveTo(newDevice);
			newDevice.linkTo(oldDevice.getCustomer());
			events.record(session, SessionEvents.Type.MOVED, Map.of("from", oldDevice.getMac(), "to", newMac));
			commands.save(GatewayCommand.deauth(oldDevice.getMac()));
		}
		authorise(session, now);
	}

	/** A blocked device keeps its session, but time runs on while it has no internet. */
	@Transactional
	public void setBlocked(Long deviceId, boolean blocked) {
		lock.acquire();
		Device device = devices.findById(deviceId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Device not found"));
		if (device.isBlocked() == blocked) {
			return;
		}
		device.setBlocked(blocked);
		Instant now = Instant.now();
		sessions.findByDeviceMacAndStatus(device.getMac(), SessionStatus.ACTIVE)
				.filter(session -> session.isRunningAt(now))
				.ifPresent(session -> {
					if (blocked) {
						commands.save(GatewayCommand.deauth(device.getMac()));
					}
					else {
						authorise(session, now);
					}
				});
	}

	@Transactional(readOnly = true)
	public Optional<Instant> runningUntil(String mac) {
		return sessions.findByDeviceMacAndStatus(mac, SessionStatus.ACTIVE)
				.filter(session -> session.isRunningAt(Instant.now()))
				.map(WifiSession::getExpiresAt);
	}

	/** Extends the running session, or opens a new one. */
	private WifiSession addTime(Device device, int minutes, Payment payment) {
		Instant now = Instant.now();
		Map<String, Object> detail = new HashMap<>();
		detail.put("minutes", minutes);
		detail.put("source", (payment != null) ? "payment" : "grant");
		if (payment != null) {
			detail.put("paymentId", payment.getId());
		}

		Optional<WifiSession> current = sessions.findByDeviceMacAndStatus(device.getMac(), SessionStatus.ACTIVE);
		WifiSession session;
		if (current.filter(found -> found.isRunningAt(now)).isPresent()) {
			session = current.get();
			session.extend(minutes);
			events.record(session, SessionEvents.Type.EXTENDED, detail);
		}
		else {
			// Out of time, but the expiry job has not reached it yet.
			current.ifPresent(finished -> end(finished, SessionStatus.EXPIRED));
			sessions.flush(); // the database allows one ACTIVE row per device, so close the old one first
			session = sessions.save(new WifiSession(payment, device, now, now.plus(Duration.ofMinutes(minutes))));
			events.record(session, SessionEvents.Type.CREATED, detail);
		}
		authorise(session, now);
		return session;
	}

	private void authorise(WifiSession session, Instant now) {
		if (!session.getDevice().isBlocked()) {
			commands.save(GatewayCommand.auth(session.getDevice().getMac(), session.minutesLeft(now)));
		}
	}

	private void end(WifiSession session, SessionStatus finalStatus) {
		session.end(finalStatus);
		events.record(session, SessionEvents.Type.valueOf(finalStatus.name()), Map.of());
		commands.save(GatewayCommand.deauth(session.getDevice().getMac()));
		log.info("Session {} is now {}", session.getId(), finalStatus);
	}

}

package com.chifie.hotspot.gateway;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.chifie.hotspot.device.DeviceRepository;
import com.chifie.hotspot.device.MacAddress;
import com.chifie.hotspot.session.SessionLock;
import com.chifie.hotspot.session.SessionStatus;
import com.chifie.hotspot.session.SessionUsage;
import com.chifie.hotspot.session.WifiSession;
import com.chifie.hotspot.session.WifiSessionRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Everything the router's agent asks for or reports. */
@Service
@RequiredArgsConstructor
public class GatewayService {

	private final SessionLock lock;
	private final GatewayCommandRepository commands;
	private final WifiSessionRepository sessions;
	private final DeviceRepository devices;
	private final SessionUsage usage;

	/** Kept in memory only: after a restart it is empty until the agent's next call. */
	@Getter
	private volatile Instant lastCheckIn;

	void checkIn() {
		this.lastCheckIn = Instant.now();
	}

	/**
	 * A command may have waited while the router was offline, so AUTH minutes are
	 * calculated again here. Otherwise a late AUTH would give free extra time.
	 */
	@Transactional
	public List<CommandResponse> pull() {
		lock.acquire();
		Instant now = Instant.now();
		List<CommandResponse> result = new ArrayList<>();
		for (GatewayCommand command : commands.findTop50ByStatusOrderById(GatewayCommand.Status.QUEUED)) {
			if (command.getType() == GatewayCommand.Type.AUTH) {
				Optional<WifiSession> session = allowedSession(command.getMac(), now);
				if (session.isEmpty()) {
					command.finish(false);
					continue;
				}
				command.updateMinutes(session.get().minutesLeft(now));
			}
			result.add(new CommandResponse(command.getId(), command.getType(), command.getMac(), command.getMinutes()));
		}
		return result;
	}

	/** Safe to repeat: a finished command is never changed again. */
	@Transactional
	public void acknowledge(Long id, boolean done) {
		GatewayCommand command = commands.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Command not found"));
		if (command.getStatus() == GatewayCommand.Status.QUEUED) {
			command.finish(done);
		}
	}

	/**
	 * Saves last-seen times and data usage, and repairs differences: a device that
	 * should be online but is not gets a new AUTH, and the other way round.
	 */
	@Transactional
	public void report(List<ClientReport> clients) {
		lock.acquire();
		Instant now = Instant.now();
		for (ClientReport client : clients) {
			String mac = MacAddress.normalise(client.mac());
			devices.recordSeen(mac);
			Optional<WifiSession> session = allowedSession(mac, now);
			if (client.authenticated()) {
				session.ifPresent(found -> usage.add(found, client.bytesIn(), client.bytesOut()));
			}
			if (client.authenticated() != session.isPresent()
					&& !commands.existsByMacAndStatus(mac, GatewayCommand.Status.QUEUED)) {
				commands.save(session.map(found -> GatewayCommand.auth(mac, found.minutesLeft(now)))
						.orElseGet(() -> GatewayCommand.deauth(mac)));
			}
		}
	}

	/** The router asks for this once after a reboot. */
	@Transactional(readOnly = true)
	public List<ActiveSessionResponse> activeSessions() {
		Instant now = Instant.now();
		return sessions.findByStatusAndExpiresAtAfter(SessionStatus.ACTIVE, now).stream()
				.filter(session -> !session.getDevice().isBlocked())
				.map(session -> new ActiveSessionResponse(session.getDevice().getMac(), session.minutesLeft(now)))
				.toList();
	}

	private Optional<WifiSession> allowedSession(String mac, Instant now) {
		return sessions.findByDeviceMacAndStatus(mac, SessionStatus.ACTIVE)
				.filter(session -> session.isRunningAt(now) && !session.getDevice().isBlocked());
	}

	public record CommandResponse(Long id, GatewayCommand.Type type, String mac, Integer minutes) {
	}

	public record ActiveSessionResponse(String mac, int minutes) {
	}

}

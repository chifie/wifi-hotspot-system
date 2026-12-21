package com.chifie.hotspot.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.chifie.hotspot.gateway.GatewayService;
import com.chifie.hotspot.payment.PaymentStatus;
import com.chifie.hotspot.session.SessionStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Everything the admin can look at. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminReportController {

	private final AdminQueries queries;
	private final GatewayService gateway;

	@GetMapping("/dashboard")
	public DashboardResponse dashboard() {
		return new DashboardResponse(queries.totals(), queries.last30Days());
	}

	@GetMapping("/sessions")
	public PageResponse<AdminQueries.SessionRow> sessions(
			@RequestParam(required = false) SessionStatus status,
			@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to,
			@RequestParam(defaultValue = "0") @PositiveOrZero int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return queries.sessions(status, from, to, page, size);
	}

	@GetMapping("/devices")
	public PageResponse<AdminQueries.DeviceRow> devices(
			@RequestParam(defaultValue = "0") @PositiveOrZero int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return queries.devices(page, size);
	}

	@GetMapping("/payments")
	public PageResponse<AdminQueries.PaymentRow> payments(
			@RequestParam(required = false) PaymentStatus status,
			@RequestParam(defaultValue = "0") @PositiveOrZero int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return queries.payments(status, page, size);
	}

	/** An old or empty lastCheckIn means the router is disconnected. */
	@GetMapping("/gateway")
	public GatewayResponse gateway() {
		return new GatewayResponse(gateway.getLastCheckIn(), queries.queuedCommands(), queries.latestCommands());
	}

	public record DashboardResponse(AdminQueries.Totals totals, List<AdminQueries.DailyRevenue> last30Days) {
	}

	public record GatewayResponse(Instant lastCheckIn, long queuedCommands, List<AdminQueries.CommandRow> latestCommands) {
	}

}

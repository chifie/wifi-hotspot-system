package com.chifie.hotspot.payment;

import java.util.Optional;

import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Provider name "job-test" keeps the job away from any other rows in the local database. */
@SpringBootTest
@Transactional
class PendingPaymentJobTests {

	private static final String PROVIDER = "job-test";

	@Autowired
	private PendingPaymentJob job;

	@Autowired
	private PaymentConfirmationService confirmations;

	@Autowired
	private WifiPackageRepository packages;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@MockitoBean
	private PaymentProvider provider;

	private Long packageId;
	private Long customerId;
	private Long deviceId;

	@BeforeEach
	void setUp() {
		when(provider.name()).thenReturn(PROVIDER);
		when(provider.checkStatus(any())).thenReturn(Optional.empty());
		packageId = packages.saveAndFlush(new WifiPackage("Test package", 60, 250, true)).getId();
		customerId = jdbc.queryForObject("INSERT INTO customers (phone) VALUES ('test-job') RETURNING id", Long.class);
		deviceId = jdbc.queryForObject("INSERT INTO devices (mac) VALUES ('02:00:00:00:00:01') RETURNING id", Long.class);
	}

	@Test
	void recentPaymentIsLeftAlone() {
		Long id = pending("REF-1", 1);
		job.checkPendingPayments();

		verify(provider, never()).checkStatus(any());
		assertThat(status(id)).isEqualTo("PENDING");
	}

	@Test
	void lostWebhookIsRecoveredByAskingTheProvider() {
		Long id = pending("REF-1", 3);
		when(provider.checkStatus("REF-1")).thenReturn(Optional.of(new PaymentResult("REF-1", "TX-1", 250, true)));
		job.checkPendingPayments();

		assertThat(status(id)).isEqualTo("SUCCESS");
	}

	@Test
	void unansweredPaymentExpiresOnlyAfterTenMinutes() {
		Long waiting = pending("REF-1", 9);
		Long tooOld = pending("REF-2", 11);
		Long neverSent = pending(null, 11);
		job.checkPendingPayments();

		assertThat(status(waiting)).isEqualTo("PENDING");
		assertThat(status(tooOld)).isEqualTo("EXPIRED");
		assertThat(status(neverSent)).isEqualTo("EXPIRED");
	}

	@Test
	void oldPaymentThatWasPaidIsConfirmedNotExpired() {
		Long id = pending("REF-1", 11);
		when(provider.checkStatus("REF-1")).thenReturn(Optional.of(new PaymentResult("REF-1", "TX-1", 250, true)));
		job.checkPendingPayments();

		assertThat(status(id)).isEqualTo("SUCCESS");
	}

	@Test
	void providerErrorKeepsPaymentPendingAndDoesNotStopTheOthers() {
		Long unknown = pending("REF-1", 12);
		Long other = pending("REF-2", 11);
		when(provider.checkStatus("REF-1")).thenThrow(new IllegalStateException("provider is down"));
		job.checkPendingPayments();

		assertThat(status(unknown)).isEqualTo("PENDING");
		assertThat(status(other)).isEqualTo("EXPIRED");
	}

	@Test
	void successAfterExpiryDoesNotChangeThePayment() {
		Long id = pending("REF-1", 11);
		job.checkPendingPayments();
		confirmations.apply(PROVIDER, new PaymentResult("REF-1", "TX-1", 250, true));

		assertThat(status(id)).isEqualTo("EXPIRED");
	}

	private Long pending(String reference, int minutesOld) {
		return jdbc.queryForObject("""
				INSERT INTO payments (customer_id, package_id, device_id, amount_tzs, provider, provider_ref, created_at)
				VALUES (?, ?, ?, 250, ?, ?, now() - make_interval(mins => ?)) RETURNING id""",
				Long.class, customerId, packageId, deviceId, PROVIDER, reference, minutesOld);
	}

	private String status(Long id) {
		entityManager.flush(); // send pending changes to the database before reading with plain SQL
		return jdbc.queryForObject("SELECT status FROM payments WHERE id = ?", String.class, id);
	}

}

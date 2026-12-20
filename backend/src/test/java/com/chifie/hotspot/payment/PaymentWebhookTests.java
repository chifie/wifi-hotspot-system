package com.chifie.hotspot.payment;

import java.nio.charset.StandardCharsets;

import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses the local Postgres; @Transactional undoes each test's inserts. */
@SpringBootTest(properties = "app.payment-provider=mock")
@AutoConfigureMockMvc
@Transactional
class PaymentWebhookTests {

	private static final String URL = "/api/payments/webhook/mock";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private MockPaymentProvider provider;

	@Autowired
	private WifiPackageRepository packages;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private Long packageId;
	private Long paymentId;
	private String reference;

	@BeforeEach
	void buyPackage() throws Exception {
		packageId = packages.save(new WifiPackage("Test package", 60, 250, true)).getId();
		paymentId = buy();
		reference = column(paymentId, "provider_ref");
	}

	@Test
	void signedSuccessConfirmsPayment() throws Exception {
		send(body(reference, "TX-TEST-1", 250, "SUCCESS")).andExpect(status().isOk());

		assertThat(column(paymentId, "status")).isEqualTo("SUCCESS");
		assertThat(column(paymentId, "transaction_id")).isEqualTo("TX-TEST-1");
		assertThat(column(paymentId, "confirmed_at")).isNotNull();
	}

	@Test
	void repeatedWebhookReturnsOkAndChangesNothing() throws Exception {
		String body = body(reference, "TX-TEST-1", 250, "SUCCESS");
		send(body).andExpect(status().isOk());
		String confirmedAt = column(paymentId, "confirmed_at");

		send(body).andExpect(status().isOk());
		send(body(reference, null, 250, "FAILED")).andExpect(status().isOk());

		assertThat(column(paymentId, "status")).isEqualTo("SUCCESS");
		assertThat(column(paymentId, "confirmed_at")).isEqualTo(confirmedAt);
	}

	@Test
	void oneTransactionCannotConfirmTwoPayments() throws Exception {
		Long secondId = buy();
		send(body(reference, "TX-TEST-1", 250, "SUCCESS")).andExpect(status().isOk());
		send(body(column(secondId, "provider_ref"), "TX-TEST-1", 250, "SUCCESS")).andExpect(status().isOk());

		assertThat(column(secondId, "status")).isEqualTo("PENDING");
	}

	@Test
	void missingOrWrongSignatureIsRejected() throws Exception {
		String body = body(reference, "TX-TEST-1", 250, "SUCCESS");
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());

		// A real signature must not work for different content.
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body)
				.header(MockPaymentProvider.SIGNATURE_HEADER, signature(body.replace("250", "1"))))
				.andExpect(status().isUnauthorized());

		assertThat(column(paymentId, "status")).isEqualTo("PENDING");
	}

	@Test
	void wrongAmountFailsPaymentButKeepsTransactionForReview() throws Exception {
		send(body(reference, "TX-TEST-1", 100, "SUCCESS")).andExpect(status().isOk());

		assertThat(column(paymentId, "status")).isEqualTo("FAILED");
		assertThat(column(paymentId, "transaction_id")).isEqualTo("TX-TEST-1");
	}

	@Test
	void refusedPaymentIsMarkedFailed() throws Exception {
		send(body(reference, null, 250, "FAILED")).andExpect(status().isOk());
		assertThat(column(paymentId, "status")).isEqualTo("FAILED");
	}

	@Test
	void badContentOrUnknownTargetsAreRejected() throws Exception {
		send("not json").andExpect(status().isBadRequest());
		send(body(reference, null, 250, "SUCCESS")).andExpect(status().isBadRequest());
		send(body("UNKNOWN", "TX-TEST-1", 250, "SUCCESS")).andExpect(status().isNotFound());
		mvc.perform(post("/api/payments/webhook/other").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void devEndpointSimulatesSuccessAndFailure() throws Exception {
		mvc.perform(post("/api/dev/payments/{id}/confirm", paymentId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESS"));
		mvc.perform(post("/api/dev/payments/{id}/confirm", buy()).param("success", "false"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FAILED"));
	}

	private Long buy() throws Exception {
		mvc.perform(post("/api/portal/purchases").contentType(MediaType.APPLICATION_JSON)
				.content("{\"mac\":\"02:00:00:00:00:01\",\"packageId\":%d,\"phone\":\"0700000001\"}".formatted(packageId)))
				.andExpect(status().isCreated());
		return jdbc.queryForObject("SELECT max(id) FROM payments WHERE package_id = ?", Long.class, packageId);
	}

	private ResultActions send(String body) throws Exception {
		return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body)
				.header(MockPaymentProvider.SIGNATURE_HEADER, signature(body)));
	}

	private String signature(String body) {
		return provider.sign(body.getBytes(StandardCharsets.UTF_8));
	}

	private static String body(String reference, String transactionId, int amount, String status) {
		String transactionJson = (transactionId == null) ? "null" : "\"" + transactionId + "\"";
		return "{\"reference\":\"%s\",\"transactionId\":%s,\"amountTzs\":%d,\"status\":\"%s\"}"
				.formatted(reference, transactionJson, amount, status);
	}

	private String column(Long id, String column) {
		entityManager.flush(); // send pending changes to the database before reading with plain SQL
		return jdbc.queryForObject("SELECT " + column + " FROM payments WHERE id = ?", String.class, id);
	}

}

package com.chifie.hotspot.session;

import com.chifie.hotspot.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** From payment to internet access, and back to no access. */
class SessionFlowTests extends ApiTestSupport {

	private static final String COMMANDS = "$[?(@.mac=='%s')].%s";

	@Autowired
	private SessionService sessions;

	private Long packageId;

	@BeforeEach
	void setUp() {
		packageId = newPackage("Test package");
	}

	@Test
	void paymentOpensSessionAndTellsTheRouter() throws Exception {
		Long payment = pay(MAC, packageId);

		mvc.perform(get("/api/portal/purchases/{id}", payment))
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.sessionStatus").value("ACTIVE"))
				.andExpect(jsonPath("$.expiresAt").isNotEmpty());
		portalStatus(MAC).andExpect(jsonPath("$.active").value(true));
		pull().andExpect(jsonPath(COMMANDS, MAC, "type").value(contains("AUTH")))
				.andExpect(jsonPath(COMMANDS, MAC, "minutes").value(contains(60)));
	}

	@Test
	void payingAgainExtendsTheSameSession() throws Exception {
		Long first = pay(MAC, packageId);
		Long second = pay(MAC, packageId);

		assertThat(sessionOf(second)).isEqualTo(sessionOf(first));
		assertThat(value(Integer.class, "SELECT (extract(epoch FROM expires_at - starts_at) / 60)::int"
				+ " FROM sessions WHERE id = ?", sessionOf(first))).isEqualTo(120);
		assertThat(events(first)).isEqualTo("CREATED,EXTENDED");
	}

	@Test
	void sessionExpiresAndTheDeviceCanBuyAgain() throws Exception {
		Long payment = pay(MAC, packageId);
		runOutOfTime(payment);
		portalStatus(MAC).andExpect(jsonPath("$.active").value(false));

		sessions.expireDue();
		assertThat(sessionStatus(payment)).isEqualTo("EXPIRED");
		assertThat(events(payment)).isEqualTo("CREATED,EXPIRED");

		assertThat(sessionOf(pay(MAC, packageId))).isNotEqualTo(sessionOf(payment));
	}

	@Test
	void buyingBeforeTheExpiryJobRunsOpensANewSession() throws Exception {
		Long old = pay(MAC, packageId);
		runOutOfTime(old);
		Long fresh = pay(MAC, packageId);

		assertThat(sessionStatus(old)).isEqualTo("EXPIRED");
		assertThat(sessionStatus(fresh)).isEqualTo("ACTIVE");
	}

	@Test
	void lateCommandGetsOnlyTheTimeThatIsLeft() throws Exception {
		Long payment = pay(MAC, packageId);
		jdbc.update("UPDATE sessions SET expires_at = now() + interval '10 minutes' WHERE id = ?", sessionOf(payment));
		pull().andExpect(jsonPath(COMMANDS, MAC, "minutes").value(contains(10)));

		runOutOfTime(payment);
		pull().andExpect(jsonPath(COMMANDS, MAC, "type").value(empty()));
	}

	@Test
	void restoreMovesTheSessionToTheNewMac() throws Exception {
		Long payment = pay(MAC, packageId);
		String transaction = transactionOf(payment);

		restore(OTHER_MAC, "0700000009", transaction).andExpect(status().isNotFound());
		restore(OTHER_MAC, PHONE, "WRONG").andExpect(status().isNotFound());
		restore(OTHER_MAC, PHONE, transaction).andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(true));

		portalStatus(MAC).andExpect(jsonPath("$.active").value(false));
		assertThat(events(payment)).isEqualTo("CREATED,MOVED");
		pull().andExpect(jsonPath(COMMANDS, MAC, "type").value(contains("DEAUTH")))
				.andExpect(jsonPath(COMMANDS, OTHER_MAC, "type").value(contains("AUTH")));
	}

	@Test
	void secondPaymentCanAlsoRestoreTheSession() throws Exception {
		pay(MAC, packageId);
		Long second = pay(MAC, packageId);
		restore(OTHER_MAC, PHONE, transactionOf(second)).andExpect(status().isOk());
	}

	@Test
	void restoreIsRefusedWhenTheDeviceAlreadyHasTime() throws Exception {
		Long payment = pay(MAC, packageId);
		pay(OTHER_MAC, packageId);
		restore(OTHER_MAC, PHONE, transactionOf(payment)).andExpect(status().isConflict());
	}

	@Test
	void acknowledgedCommandIsNotSentAgain() throws Exception {
		pay(MAC, packageId);
		Long id = value(Long.class, "SELECT id FROM gateway_commands WHERE mac = ?", MAC);
		send(withKey(post("/api/gateway/commands/{id}/ack", id)), "{\"status\":\"DONE\"}").andExpect(status().isOk());
		send(withKey(post("/api/gateway/commands/{id}/ack", id)), "{\"status\":\"FAILED\"}").andExpect(status().isOk());

		assertThat(value(String.class, "SELECT status FROM gateway_commands WHERE id = ?", id)).isEqualTo("DONE");
		pull().andExpect(jsonPath(COMMANDS, MAC, "type").value(empty()));
	}

	@Test
	void usageIsAddedUpEvenWhenTheRouterRestartsItsCounters() throws Exception {
		Long payment = pay(MAC, packageId);
		report(MAC, true, 100, 1000);
		report(MAC, true, 150, 1500);
		report(MAC, true, 30, 200); // restarted from zero

		assertThat(value(Long.class, "SELECT bytes_in FROM sessions WHERE id = ?", sessionOf(payment))).isEqualTo(180);
		assertThat(value(Long.class, "SELECT bytes_out FROM sessions WHERE id = ?", sessionOf(payment))).isEqualTo(1700);
	}

	@Test
	void reportRepairsDevicesThatAreInTheWrongState() throws Exception {
		pay(MAC, packageId);
		jdbc.update("UPDATE gateway_commands SET status = 'FAILED' WHERE mac = ?", MAC);
		report(MAC, false, 0, 0); // paid, but the router does not let it in
		report(MAC, false, 0, 0); // must not queue the same command twice
		report(OTHER_MAC, true, 0, 0); // online without paying

		pull().andExpect(jsonPath(COMMANDS, MAC, "type").value(contains("AUTH")))
				.andExpect(jsonPath(COMMANDS, OTHER_MAC, "type").value(contains("DEAUTH")));
	}

	@Test
	void routerCanAskForAllActiveSessionsAfterReboot() throws Exception {
		pay(MAC, packageId);
		gateway(get("/api/gateway/active-sessions")).andExpect(status().isOk())
				.andExpect(jsonPath(COMMANDS, MAC, "minutes").value(contains(60)));
	}

	@Test
	void gatewayNeedsTheKeyAndInputIsChecked() throws Exception {
		mvc.perform(get("/api/gateway/commands")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/gateway/commands").header("X-Api-Key", "wrong")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/portal/status").param("mac", "bad")).andExpect(status().isBadRequest());
		send(withKey(post("/api/gateway/clients")),
				"{\"clients\":[{\"mac\":\"bad\",\"authenticated\":true,\"bytesIn\":0,\"bytesOut\":0}]}")
				.andExpect(status().isBadRequest());
	}

	private ResultActions pull() throws Exception {
		ResultActions result = gateway(get("/api/gateway/commands")).andExpect(status().isOk());
		sync();
		return result;
	}

	private ResultActions portalStatus(String mac) throws Exception {
		sync();
		return mvc.perform(get("/api/portal/status").param("mac", mac)).andExpect(status().isOk());
	}

	private ResultActions restore(String mac, String phone, String transaction) throws Exception {
		return send(post("/api/portal/restore"), "{\"mac\":\"%s\",\"phone\":\"%s\",\"transactionId\":\"%s\"}"
				.formatted(mac, phone, transaction));
	}

	private void report(String mac, boolean authenticated, long in, long out) throws Exception {
		send(withKey(post("/api/gateway/clients")),
				"{\"clients\":[{\"mac\":\"%s\",\"authenticated\":%s,\"bytesIn\":%d,\"bytesOut\":%d}]}"
						.formatted(mac, authenticated, in, out)).andExpect(status().isOk());
	}

	private void runOutOfTime(Long payment) {
		jdbc.update("UPDATE sessions SET starts_at = now() - interval '2 hours', expires_at = now() - interval '1 minute'"
				+ " WHERE id = ?", sessionOf(payment));
	}

	private String transactionOf(Long payment) {
		return value(String.class, "SELECT transaction_id FROM payments WHERE id = ?", payment);
	}

	private String sessionStatus(Long payment) {
		return value(String.class, "SELECT status FROM sessions WHERE id = ?", sessionOf(payment));
	}

	private String events(Long payment) {
		return value(String.class, "SELECT string_agg(type, ',' ORDER BY id) FROM session_events WHERE session_id = ?",
				sessionOf(payment));
	}

}

package com.chifie.hotspot.admin;

import com.chifie.hotspot.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminApiTests extends ApiTestSupport {

	private static final String USER = "test-owner";
	private static final String PASSWORD = "a-good-password";

	@Autowired
	private AdminUserRepository admins;

	@Autowired
	private PasswordEncoder passwords;

	private String token;
	private Long packageId;

	@BeforeEach
	void logIn() throws Exception {
		admins.saveAndFlush(new AdminUser(USER, passwords.encode(PASSWORD), "OWNER"));
		token = JsonPath.read(body(login(USER, PASSWORD).andExpect(status().isOk())), "$.token");
		packageId = newPackage("Test package");
	}

	@Test
	void wrongLoginIsRejected() throws Exception {
		login(USER, "wrong").andExpect(status().isUnauthorized());
		login("nobody", PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void adminNeedsAValidToken() throws Exception {
		mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
		mvc.perform(withKey(get("/api/admin/dashboard"))).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + token + "x"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void dashboardCountsNewSales() throws Exception {
		String before = body(admin(get("/api/admin/dashboard")));
		pay(MAC, packageId);
		String after = body(admin(get("/api/admin/dashboard")).andExpect(status().isOk())
				.andExpect(jsonPath("$.last30Days.length()").value(30)));

		assertThat(number(after, "$.totals.revenueToday") - number(before, "$.totals.revenueToday")).isEqualTo(250);
		assertThat(number(after, "$.totals.revenueThisMonth") - number(before, "$.totals.revenueThisMonth")).isEqualTo(250);
		assertThat(number(after, "$.totals.activeSessions") - number(before, "$.totals.activeSessions")).isEqualTo(1);
		assertThat(number(after, "$.last30Days[29].revenueTzs") - number(before, "$.last30Days[29].revenueTzs"))
				.isEqualTo(250);
	}

	@Test
	void listsCanBeFilteredAndPaged() throws Exception {
		Long payment = pay(MAC, packageId);
		admin(get("/api/admin/sessions").param("status", "ACTIVE").param("from", "2020-01-01").param("to", "2100-01-01"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[0].mac").value(MAC))
				.andExpect(jsonPath("$.items[0].phone").value("255700000001"))
				.andExpect(jsonPath("$.items[0].packageName").value("Test package"));
		admin(get("/api/admin/sessions").param("to", "2020-01-01")).andExpect(jsonPath("$.total").value(0));
		admin(get("/api/admin/payments").param("status", "SUCCESS").param("size", "1"))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].id").value(payment));
		admin(get("/api/admin/devices")).andExpect(jsonPath("$.items[?(@.mac=='" + MAC + "')].phone").value("255700000001"));
		admin(get("/api/admin/gateway")).andExpect(jsonPath("$.latestCommands[0].type").value("AUTH"));

		admin(get("/api/admin/payments").param("size", "1000")).andExpect(status().isBadRequest());
		admin(get("/api/admin/payments").param("status", "NOPE")).andExpect(status().isBadRequest());
	}

	@Test
	void sessionCanBeRevokedOnce() throws Exception {
		Long session = sessionOf(pay(MAC, packageId));
		admin(post("/api/admin/sessions/{id}/revoke", session)).andExpect(status().isOk());
		admin(post("/api/admin/sessions/{id}/revoke", session)).andExpect(status().isConflict());

		assertThat(value(String.class, "SELECT status FROM sessions WHERE id = ?", session)).isEqualTo("REVOKED");
		assertThat(lastCommand()).isEqualTo("DEAUTH");
	}

	@Test
	void freeTimeCanBeGranted() throws Exception {
		admin(json(post("/api/admin/sessions/grant"), "{\"mac\":\"" + MAC + "\",\"minutes\":30}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.sessionId").isNumber());
		assertThat(lastCommand()).isEqualTo("AUTH");
		admin(json(post("/api/admin/sessions/grant"), "{\"mac\":\"" + MAC + "\",\"minutes\":0}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void blockingCutsTheDeviceOffAndUnblockingGivesTheTimeBack() throws Exception {
		pay(MAC, packageId);
		Long device = value(Long.class, "SELECT id FROM devices WHERE mac = ?", MAC);

		admin(json(patch("/api/admin/devices/{id}", device), "{\"blocked\":true}")).andExpect(status().isOk());
		assertThat(lastCommand()).isEqualTo("DEAUTH");
		admin(json(patch("/api/admin/devices/{id}", device), "{\"blocked\":false}")).andExpect(status().isOk());
		assertThat(lastCommand()).isEqualTo("AUTH");
	}

	@Test
	void packagesCanBeChanged() throws Exception {
		newPackage("Other package");
		admin(json(put("/api/admin/packages/{id}", packageId),
				"{\"name\":\"New name\",\"durationMinutes\":90,\"priceTzs\":300,\"active\":false}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.priceTzs").value(300));
		admin(get("/api/admin/packages")).andExpect(jsonPath("$[?(@.name=='New name')].active").value(false));
		admin(json(put("/api/admin/packages/{id}", packageId),
				"{\"name\":\"x\",\"durationMinutes\":90,\"priceTzs\":-1,\"active\":true}")).andExpect(status().isBadRequest());
	}

	@Test
	void packageNamesMustBeUnique() throws Exception {
		newPackage("Other package");
		mvc.perform(json(put("/api/admin/packages/{id}", packageId),
				"{\"name\":\"Other package\",\"durationMinutes\":90,\"priceTzs\":300,\"active\":true}")
				.header("Authorization", "Bearer " + token)).andExpect(status().isConflict());
	}

	@Test
	void apiDocumentationIsAvailable() throws Exception {
		mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/portal/restore']").exists());
	}

	private ResultActions login(String user, String password) throws Exception {
		return send(post("/api/admin/auth/login"), "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(user, password));
	}

	private ResultActions admin(MockHttpServletRequestBuilder request) throws Exception {
		sync();
		ResultActions result = mvc.perform(request.header("Authorization", "Bearer " + token));
		sync();
		return result;
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String json) {
		return request.contentType("application/json").content(json);
	}

	private String lastCommand() {
		return value(String.class, "SELECT type FROM gateway_commands WHERE mac = ? ORDER BY id DESC LIMIT 1", MAC);
	}

	private static long number(String json, String path) {
		return ((Number) JsonPath.read(json, path)).longValue();
	}

}

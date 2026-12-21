package com.chifie.hotspot;

import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared helpers. Uses the local Postgres; @Transactional undoes each test's changes. */
@SpringBootTest(properties = "app.payment-provider=mock")
@AutoConfigureMockMvc
@Transactional
public abstract class ApiTestSupport {

	protected static final String MAC = "02:00:00:00:00:01";
	protected static final String OTHER_MAC = "02:00:00:00:00:02";
	protected static final String PHONE = "0700000001";

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JdbcTemplate jdbc;

	@Autowired
	protected WifiPackageRepository packages;

	@Autowired
	private EntityManager entityManager;

	@Value("${app.gateway-api-key}")
	private String gatewayKey;

	protected Long newPackage(String name) {
		return packages.saveAndFlush(new WifiPackage(name, 60, 250, true)).getId();
	}

	/** Buys and pays; returns the payment id. */
	protected Long pay(String mac, Long packageId) throws Exception {
		String bought = body(send(post("/api/portal/purchases"),
				"{\"mac\":\"%s\",\"packageId\":%d,\"phone\":\"%s\"}".formatted(mac, packageId, PHONE))
				.andExpect(status().isCreated()));
		Long id = ((Number) JsonPath.read(bought, "$.id")).longValue();
		mvc.perform(post("/api/dev/payments/{id}/confirm", id)).andExpect(status().isOk());
		sync();
		return id;
	}

	protected ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
		ResultActions result = mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
		sync();
		return result;
	}

	protected ResultActions gateway(MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.header("X-Api-Key", gatewayKey));
	}

	protected MockHttpServletRequestBuilder withKey(MockHttpServletRequestBuilder request) {
		return request.header("X-Api-Key", gatewayKey);
	}

	/** Writes waiting changes and forgets loaded objects, as if each request had its own transaction. */
	protected void sync() {
		entityManager.flush();
		entityManager.clear();
	}

	protected <T> T value(Class<T> type, String sql, Object... args) {
		sync();
		return jdbc.queryForObject(sql, type, args);
	}

	protected Long sessionOf(Long paymentId) {
		return value(Long.class, "SELECT session_id FROM payments WHERE id = ?", paymentId);
	}

	protected static String body(ResultActions result) throws Exception {
		return result.andReturn().getResponse().getContentAsString();
	}

}

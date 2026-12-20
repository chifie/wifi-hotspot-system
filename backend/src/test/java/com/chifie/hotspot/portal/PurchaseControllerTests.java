package com.chifie.hotspot.portal;

import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import com.chifie.hotspot.payment.PaymentProvider;
import com.chifie.hotspot.payment.PaymentProviderException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses the local Postgres; @Transactional undoes each test's inserts. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PurchaseControllerTests {

	private static final String MAC = "02:00:00:00:00:01";
	private static final String PHONE = "0700000001";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private WifiPackageRepository packages;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@MockitoBean
	private PaymentProvider provider;

	private Long packageId;

	@BeforeEach
	void setUp() {
		packageId = packages.save(new WifiPackage("Test package", 60, 250, true)).getId();
		when(provider.name()).thenReturn("test");
		when(provider.initiate(anyLong(), anyString(), anyInt())).thenReturn("REF-1", "REF-2"); // a new reference each time
	}

	@Test
	void createsPendingPaymentAndAsksProviderForPush() throws Exception {
		buy(MAC, packageId, PHONE)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.packageName").value("Test package"))
				.andExpect(jsonPath("$.amountTzs").value(250))
				.andExpect(jsonPath("$.phone").doesNotExist());

		verify(provider).initiate(anyLong(), eq("255700000001"), eq(250));
		assertThat(paymentColumn("provider_ref")).isEqualTo("REF-1");
	}

	@Test
	void purchaseCanBePolled() throws Exception {
		buy(MAC, packageId, PHONE).andExpect(status().isCreated());
		Long id = jdbc.queryForObject("SELECT id FROM payments WHERE package_id = ?", Long.class, packageId);

		mvc.perform(get("/api/portal/purchases/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.status").value("PENDING"));
	}

	@Test
	void sameCustomerAndDeviceAreReusedWhateverTheFormat() throws Exception {
		buy("02-00-00-00-00-ab", packageId, "0700000001").andExpect(status().isCreated());
		buy("02:00:00:00:00:AB", packageId, "+255700000001").andExpect(status().isCreated());

		assertThat(count("SELECT count(*) FROM customers WHERE phone = '255700000001'")).isEqualTo(1);
		assertThat(count("SELECT count(*) FROM devices WHERE mac = '02:00:00:00:00:AB'")).isEqualTo(1);
		assertThat(count("SELECT count(*) FROM payments WHERE package_id = " + packageId)).isEqualTo(2);
	}

	@ParameterizedTest
	@CsvSource({ "not-a-mac,0700000001", "02:00:00:00:00:01,12345", "02:00:00:00:00:01,0800000001", ",0700000001" })
	void rejectsBadInput(String mac, String phone) throws Exception {
		buy(mac, packageId, phone).andExpect(status().isBadRequest());
		verify(provider, never()).initiate(any(), any(), anyInt());
	}

	@Test
	void inactivePackageCannotBeBought() throws Exception {
		Long inactive = packages.save(new WifiPackage("Test off", 60, 250, false)).getId();
		buy(MAC, inactive, PHONE).andExpect(status().isNotFound());
	}

	@Test
	void blockedDeviceCannotBuy() throws Exception {
		jdbc.update("INSERT INTO devices (mac, blocked) VALUES (?, TRUE)", MAC);
		buy(MAC, packageId, PHONE).andExpect(status().isForbidden());
		verify(provider, never()).initiate(any(), any(), anyInt());
	}

	@Test
	void paymentIsFailedWhenProviderRefuses() throws Exception {
		when(provider.initiate(anyLong(), anyString(), anyInt()))
				.thenThrow(new PaymentProviderException("refused"));

		buy(MAC, packageId, PHONE).andExpect(status().isBadGateway());
		assertThat(paymentColumn("status")).isEqualTo("FAILED");
	}

	@Test
	void unknownPurchaseIsNotFound() throws Exception {
		mvc.perform(get("/api/portal/purchases/{id}", -1)).andExpect(status().isNotFound());
	}

	private ResultActions buy(String mac, Long packageId, String phone) throws Exception {
		String macJson = (mac == null) ? "null" : "\"" + mac + "\"";
		return mvc.perform(post("/api/portal/purchases").contentType(MediaType.APPLICATION_JSON)
				.content("{\"mac\":%s,\"packageId\":%d,\"phone\":\"%s\"}".formatted(macJson, packageId, phone)));
	}

	private String paymentColumn(String column) {
		entityManager.flush(); // send pending changes to the database before reading with plain SQL
		return jdbc.queryForObject("SELECT " + column + " FROM payments WHERE package_id = ?", String.class, packageId);
	}

	private int count(String sql) {
		entityManager.flush();
		return jdbc.queryForObject(sql, Integer.class);
	}

}

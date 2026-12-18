package com.chifie.hotspot.portal;

import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses the local Postgres; @Transactional undoes each test's inserts. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PortalPackageControllerTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private WifiPackageRepository packages;

	@Test
	void listsActivePackagesShortestFirstWithoutLogin() throws Exception {
		packages.save(new WifiPackage("Test 2 min", 2, 20, true));
		packages.save(new WifiPackage("Test 1 min", 1, 10, true));

		mvc.perform(get("/api/portal/packages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").isNumber())
				.andExpect(jsonPath("$[0].name").value("Test 1 min"))
				.andExpect(jsonPath("$[0].durationMinutes").value(1))
				.andExpect(jsonPath("$[0].priceTzs").value(10))
				.andExpect(jsonPath("$[0].active").doesNotExist())
				.andExpect(jsonPath("$[1].name").value("Test 2 min"));
	}

	@Test
	void hidesInactivePackages() throws Exception {
		packages.save(new WifiPackage("Test hidden", 1, 10, false));

		mvc.perform(get("/api/portal/packages"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].name").value(not(hasItem("Test hidden"))));
	}

	@Test
	void otherEndpointsNeedLogin() throws Exception {
		mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
	}

}

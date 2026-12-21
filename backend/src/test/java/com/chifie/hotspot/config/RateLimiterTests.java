package com.chifie.hotspot.config;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class RateLimiterTests {

	private static final String GOOD = "x".repeat(32);

	@Test
	void blocksOnlyTheKeyThatWentOverTheLimit() {
		RateLimiter limiter = new RateLimiter(true);
		limiter.check("a", 2, Duration.ofMinutes(1));
		limiter.check("a", 2, Duration.ofMinutes(1));
		assertThatExceptionOfType(ResponseStatusException.class)
				.isThrownBy(() -> limiter.check("a", 2, Duration.ofMinutes(1)))
				.satisfies(ex -> assertThat(ex.getStatusCode().value()).isEqualTo(429));
		limiter.check("b", 2, Duration.ofMinutes(1));
	}

	@Test
	void allowsAgainWhenThePeriodIsOver() throws InterruptedException {
		RateLimiter limiter = new RateLimiter(true);
		limiter.check("a", 1, Duration.ofMillis(20));
		Thread.sleep(40);
		limiter.check("a", 1, Duration.ofMillis(20));
	}

	@Test
	void productionRefusesDevelopmentSettings() {
		new ProductionCheck(GOOD, GOOD, GOOD, "real");
		assertThatIllegalStateException().isThrownBy(() -> new ProductionCheck(GOOD, GOOD, GOOD, "mock"));
		assertThatIllegalStateException().isThrownBy(() -> new ProductionCheck(GOOD, "dev_gateway_key", GOOD, "real"));
	}

}

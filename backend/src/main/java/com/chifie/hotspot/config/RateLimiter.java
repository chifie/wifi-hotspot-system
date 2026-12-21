package com.chifie.hotspot.config;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Counts requests per key and answers 429 when there are too many. The counts
 * live in memory, which is enough while one copy of the backend is running.
 */
@Component
public class RateLimiter {

	private record Window(long endsAt, int count) {
	}

	private final Map<String, Window> windows = new ConcurrentHashMap<>();
	private final boolean enabled;

	public RateLimiter(@Value("${app.rate-limit-enabled:true}") boolean enabled) {
		this.enabled = enabled;
	}

	public void check(String key, int limit, Duration period) {
		if (!enabled) {
			return;
		}
		long now = System.nanoTime();
		Window window = windows.compute(key, (ignored, old) -> (old == null || old.endsAt() - now <= 0)
				? new Window(now + period.toNanos(), 1) : new Window(old.endsAt(), old.count() + 1));
		if (window.count() > limit) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests, try again later");
		}
	}

	@Scheduled(fixedDelay = 60_000)
	void forgetOldWindows() {
		long now = System.nanoTime();
		windows.values().removeIf(window -> window.endsAt() - now <= 0);
	}

}

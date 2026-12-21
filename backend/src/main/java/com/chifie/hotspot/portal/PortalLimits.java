package com.chifie.hotspot.portal;

import java.time.Duration;

import com.chifie.hotspot.config.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Limits for the public endpoints. All guests share the home router's single
 * public IP address, so limits per IP are generous and limits per phone are strict.
 */
@Component
@RequiredArgsConstructor
public class PortalLimits implements WebMvcConfigurer, HandlerInterceptor {

	private static final Duration MINUTE = Duration.ofMinutes(1);
	private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

	private final RateLimiter limiter;

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(this).addPathPatterns("/api/portal/**");
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		limiter.check("portal:" + request.getRemoteAddr(), 600, MINUTE);
		return true;
	}

	/** The phone limit stops anyone from flooding a stranger with payment prompts. */
	void checkPurchase(String ip, String mac, String phone) {
		limiter.check("buy-ip:" + ip, 60, TEN_MINUTES);
		limiter.check("buy-mac:" + mac, 5, TEN_MINUTES);
		limiter.check("buy-phone:" + phone, 5, TEN_MINUTES);
	}

	/** Stops guessing of transaction IDs. */
	void checkRestore(String ip, String mac, String phone) {
		limiter.check("restore-ip:" + ip, 30, TEN_MINUTES);
		limiter.check("restore-mac:" + mac, 5, TEN_MINUTES);
		limiter.check("restore-phone:" + phone, 5, TEN_MINUTES);
	}

}

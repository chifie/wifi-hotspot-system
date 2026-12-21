package com.chifie.hotspot.admin;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.chifie.hotspot.config.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AdminAuthController {

	private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);

	private final AdminUserRepository admins;
	private final PasswordEncoder passwords;
	private final JwtEncoder jwt;
	private final RateLimiter limiter;
	private final String unusedHash;

	public AdminAuthController(AdminUserRepository admins, PasswordEncoder passwords, JwtEncoder jwt,
			RateLimiter limiter) {
		this.admins = admins;
		this.passwords = passwords;
		this.jwt = jwt;
		this.limiter = limiter;
		this.unusedHash = passwords.encode("no account has this password");
	}

	@PostMapping("/api/admin/auth/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
		limiter.check("login:" + http.getRemoteAddr(), 10, Duration.ofMinutes(10));

		// A hash is checked even for unknown names, so response time does not reveal which names exist.
		Optional<AdminUser> admin = admins.findByUsername(request.username());
		boolean matches = passwords.matches(request.password(),
				admin.map(AdminUser::getPasswordHash).orElse(unusedHash));
		if (admin.isEmpty() || !matches) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
		}

		Instant now = Instant.now();
		Instant expiresAt = now.plus(TOKEN_LIFETIME);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(admin.get().getUsername())
				.claim("roles", List.of(admin.get().getRole()))
				.issuedAt(now)
				.expiresAt(expiresAt)
				.build();
		String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return new LoginResponse(token, expiresAt);
	}

	public record LoginRequest(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 72) String password) {
	}

	public record LoginResponse(String token, Instant expiresAt) {
	}

}

package com.chifie.hotspot.admin;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the owner account from ADMIN_USERNAME and ADMIN_PASSWORD when no account exists yet. */
@Slf4j
@Component
public class FirstAdminSetup implements ApplicationRunner {

	private final AdminUserRepository admins;
	private final PasswordEncoder passwords;
	private final String username;
	private final String password;

	public FirstAdminSetup(AdminUserRepository admins, PasswordEncoder passwords,
			@Value("${app.admin-username}") String username, @Value("${app.admin-password}") String password) {
		this.admins = admins;
		this.passwords = passwords;
		this.username = username;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (admins.count() > 0) {
			return;
		}
		if (password.length() < 10) {
			log.warn("No admin account yet. Set ADMIN_PASSWORD (10 characters or more) and restart to create one.");
			return;
		}
		admins.save(new AdminUser(username, passwords.encode(password), "OWNER"));
		log.info("Created the owner account '{}'", username);
	}

}

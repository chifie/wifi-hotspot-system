package com.chifie.hotspot.gateway;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** An instruction waiting for the router: let this MAC in (AUTH) or cut it off (DEAUTH). */
@Entity
@Table(name = "gateway_commands")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GatewayCommand {

	public enum Type {
		AUTH, DEAUTH
	}

	public enum Status {
		QUEUED, DONE, FAILED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Type type;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 17)
	private String mac;

	private Integer minutes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Status status;

	private Instant executedAt;

	private GatewayCommand(Type type, String mac, Integer minutes) {
		this.type = type;
		this.mac = mac;
		this.minutes = minutes;
		this.status = Status.QUEUED;
	}

	public static GatewayCommand auth(String mac, int minutes) {
		return new GatewayCommand(Type.AUTH, mac, minutes);
	}

	public static GatewayCommand deauth(String mac) {
		return new GatewayCommand(Type.DEAUTH, mac, null);
	}

	void updateMinutes(int minutes) {
		this.minutes = minutes;
	}

	void finish(boolean done) {
		this.status = done ? Status.DONE : Status.FAILED;
		this.executedAt = Instant.now();
	}

}

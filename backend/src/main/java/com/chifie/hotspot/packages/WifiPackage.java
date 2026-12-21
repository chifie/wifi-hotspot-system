package com.chifie.hotspot.packages;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One row of the "packages" table: an amount of Wi-Fi time and its price. */
@Entity
@Table(name = "packages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // required by JPA
public class WifiPackage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String name;

	@Column(nullable = false)
	private int durationMinutes;

	@Column(nullable = false)
	private int priceTzs;

	@Column(nullable = false)
	private boolean active;

	public WifiPackage(String name, int durationMinutes, int priceTzs, boolean active) {
		this.name = name;
		this.durationMinutes = durationMinutes;
		this.priceTzs = priceTzs;
		this.active = active;
	}

	public void update(String name, int durationMinutes, int priceTzs, boolean active) {
		this.name = name;
		this.durationMinutes = durationMinutes;
		this.priceTzs = priceTzs;
		this.active = active;
	}

}

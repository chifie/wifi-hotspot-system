package com.chifie.hotspot.payment;

import java.time.Instant;

import com.chifie.hotspot.customer.Customer;
import com.chifie.hotspot.device.Device;
import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.session.WifiSession;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One attempt to buy a package. It starts as PENDING. */
@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "package_id")
	private WifiPackage wifiPackage;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "device_id")
	private Device device;

	/** The session this payment bought time on; empty until the payment succeeds. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "session_id")
	private WifiSession session;

	/** Copied from the package, so a later price change does not alter old payments. */
	@Column(nullable = false)
	private int amountTzs;

	@Column(nullable = false, length = 30)
	private String provider;

	@Column(length = 100)
	private String providerRef;

	/** The mobile-money transaction ID; empty until the provider reports it. */
	@Column(unique = true, length = 100)
	private String transactionId;

	private Instant confirmedAt;

	/** Filled in by the database default, so Java only reads it. */
	@Column(insertable = false, updatable = false)
	private Instant createdAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private PaymentStatus status;

	public Payment(Customer customer, WifiPackage wifiPackage, Device device, String provider) {
		this.customer = customer;
		this.wifiPackage = wifiPackage;
		this.device = device;
		this.amountTzs = wifiPackage.getPriceTzs();
		this.provider = provider;
		this.status = PaymentStatus.PENDING;
	}

	public void pushSent(String providerRef) {
		this.providerRef = providerRef;
	}

	public void pushRefused() {
		this.status = PaymentStatus.FAILED;
	}

	void confirm(String transactionId) {
		this.transactionId = transactionId;
		this.confirmedAt = Instant.now();
		this.status = PaymentStatus.SUCCESS;
	}

	public void assignTo(WifiSession session) {
		this.session = session;
	}

	void expire() {
		this.status = PaymentStatus.EXPIRED;
	}

	/** Keeps the transaction ID, if money moved, so the owner can review it. */
	void fail(String transactionId) {
		this.transactionId = transactionId;
		this.status = PaymentStatus.FAILED;
	}

}

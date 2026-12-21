package com.chifie.hotspot.device;

import com.chifie.hotspot.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A phone or laptop, known by its MAC address (stored as AA:BB:CC:DD:EE:FF). */
@Entity
@Table(name = "devices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Device {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@JdbcTypeCode(SqlTypes.CHAR) // the column is CHAR(17), not VARCHAR
	@Column(nullable = false, unique = true, length = 17)
	private String mac;

	/** The last customer who really paid on this device. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "customer_id")
	private Customer customer;

	@Setter
	@Column(nullable = false)
	private boolean blocked;

	public void linkTo(Customer newCustomer) {
		this.customer = newCustomer;
	}

}

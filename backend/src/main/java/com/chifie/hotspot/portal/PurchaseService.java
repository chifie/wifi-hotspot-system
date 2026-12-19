package com.chifie.hotspot.portal;

import com.chifie.hotspot.customer.Customer;
import com.chifie.hotspot.customer.CustomerRepository;
import com.chifie.hotspot.device.Device;
import com.chifie.hotspot.device.DeviceRepository;
import com.chifie.hotspot.packages.WifiPackage;
import com.chifie.hotspot.packages.WifiPackageRepository;
import com.chifie.hotspot.payment.Payment;
import com.chifie.hotspot.payment.PaymentProvider;
import com.chifie.hotspot.payment.PaymentProviderException;
import com.chifie.hotspot.payment.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseService {

	private final WifiPackageRepository packages;
	private final CustomerRepository customers;
	private final DeviceRepository devices;
	private final PaymentRepository payments;
	private final PaymentProvider provider;
	private final TransactionTemplate transaction;

	/**
	 * The PENDING payment is committed before the provider is called. The record
	 * therefore exists even if we crash, and no database transaction stays open
	 * while waiting for the provider's network.
	 */
	public PurchaseResponse start(PurchaseRequest request) {
		String phone = request.normalisedPhone();
		Payment pending = transaction.execute(tx -> savePending(request, phone));

		try {
			String providerRef = provider.initiate(pending.getId(), phone, pending.getAmountTzs());
			transaction.executeWithoutResult(tx -> load(pending.getId()).pushSent(providerRef));
		}
		catch (PaymentProviderException ex) {
			log.warn("Provider refused payment {}: {}", pending.getId(), ex.getMessage());
			transaction.executeWithoutResult(tx -> load(pending.getId()).pushRefused());
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment could not be started");
		}
		return find(pending.getId());
	}

	public PurchaseResponse find(Long id) {
		return PurchaseResponse.from(load(id));
	}

	private Payment savePending(PurchaseRequest request, String phone) {
		WifiPackage wifiPackage = packages.findById(request.packageId())
				.filter(WifiPackage::isActive)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Package not found"));

		String mac = request.normalisedMac();
		devices.recordSeen(mac);
		Device device = devices.findByMac(mac).orElseThrow();
		if (device.isBlocked()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Device is blocked");
		}

		customers.insertIfMissing(phone);
		Customer customer = customers.findByPhone(phone).orElseThrow();

		return payments.save(new Payment(customer, wifiPackage, device, provider.name()));
	}

	private Payment load(Long id) {
		return payments.findWithWifiPackageById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase not found"));
	}

}

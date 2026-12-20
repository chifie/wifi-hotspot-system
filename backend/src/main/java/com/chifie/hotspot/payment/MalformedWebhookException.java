package com.chifie.hotspot.payment;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** The signature is valid but the content cannot be understood. */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class MalformedWebhookException extends RuntimeException {

	public MalformedWebhookException(String message) {
		super(message);
	}

}

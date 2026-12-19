package com.opspulse.exception;

public class InvalidPayloadException
        extends RuntimeException {

    public InvalidPayloadException(String message) {
        super(message);
    }
}
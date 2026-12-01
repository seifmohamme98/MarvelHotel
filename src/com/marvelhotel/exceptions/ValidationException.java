package com.marvelhotel.exceptions;

/** The request itself is invalid: bad dates, bad guest count, weak password. */
public class ValidationException extends HotelException {

    public ValidationException(String message) {
        super(message);
    }
}

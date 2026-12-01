package com.marvelhotel.exceptions;

/** Signed in, but not allowed to do this (e.g. cancelling someone else's booking). */
public class ForbiddenException extends HotelException {

    public ForbiddenException(String message) {
        super(message);
    }
}

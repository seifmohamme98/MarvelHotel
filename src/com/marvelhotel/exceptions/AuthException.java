package com.marvelhotel.exceptions;

/** Sign-in failed or the caller is not signed in. */
public class AuthException extends HotelException {

    public AuthException(String message) {
        super(message);
    }
}

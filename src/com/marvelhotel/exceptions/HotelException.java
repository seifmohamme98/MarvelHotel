package com.marvelhotel.exceptions;

/**
 * Base checked exception for every business and storage failure in the app.
 * The console and API layers catch HotelException and turn it into a friendly
 * message instead of crashing.
 */
public class HotelException extends Exception {

    public HotelException(String message) {
        super(message);
    }

    public HotelException(String message, Throwable cause) {
        super(message, cause);
    }
}

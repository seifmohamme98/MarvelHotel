package com.marvelhotel.exceptions;

/** No booking with the requested id. */
public class BookingNotFoundException extends HotelException {

    public BookingNotFoundException(String bookingId) {
        super("No booking with id " + bookingId + ".");
    }
}

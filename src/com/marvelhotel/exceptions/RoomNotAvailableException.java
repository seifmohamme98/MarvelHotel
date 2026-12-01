package com.marvelhotel.exceptions;

/** The room exists but cannot be booked: disabled by admin or already booked. */
public class RoomNotAvailableException extends HotelException {

    public RoomNotAvailableException(String message) {
        super(message);
    }
}

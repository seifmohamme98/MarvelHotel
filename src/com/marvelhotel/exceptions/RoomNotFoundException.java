package com.marvelhotel.exceptions;

/** No room with the requested id. */
public class RoomNotFoundException extends HotelException {

    public RoomNotFoundException(String roomId) {
        super("No room with id " + roomId + ".");
    }
}

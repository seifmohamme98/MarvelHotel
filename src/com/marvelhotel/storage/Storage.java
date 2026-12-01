package com.marvelhotel.storage;

import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.User;

import java.util.Collection;
import java.util.List;

/**
 * Persistence contract. Two implementations are provided:
 * {@link SQLiteStorage} (database handling, the default) and
 * {@link CsvStorage} (plain file handling, useful for demos and tests).
 * Services only ever see this interface, so swapping the storage
 * technology touches no business logic.
 */
public interface Storage {

    /** Creates the storage area (files / tables) if it does not exist yet. */
    void init() throws HotelException;

    List<Room> loadRooms() throws HotelException;

    List<User> loadUsers() throws HotelException;

    List<Booking> loadBookings() throws HotelException;

    /** Persists the full room catalog (inserts and updates). */
    void saveRooms(Collection<Room> rooms) throws HotelException;

    /** Persists all users (inserts and updates). */
    void saveUsers(Collection<User> users) throws HotelException;

    /** Persists all bookings (inserts and updates). */
    void saveBookings(Collection<Booking> bookings) throws HotelException;

    /** Human-readable description for the console footer, e.g. the db path. */
    String describe();

    default void close() {
    }
}

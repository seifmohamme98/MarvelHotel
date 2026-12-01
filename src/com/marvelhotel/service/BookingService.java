package com.marvelhotel.service;

import com.marvelhotel.exceptions.BookingNotFoundException;
import com.marvelhotel.exceptions.ForbiddenException;
import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.exceptions.RoomNotAvailableException;
import com.marvelhotel.exceptions.RoomNotFoundException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.BookingStatus;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.RoomType;
import com.marvelhotel.model.User;
import com.marvelhotel.storage.Storage;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Creates, lists and cancels bookings, and answers availability questions.
 * All bookings sit in an ArrayList (a collection) and are mirrored to storage
 * after every change.
 */
public class BookingService {

    private final Storage storage;
    private final HotelService hotelService;
    private final List<Booking> bookings = new ArrayList<>();
    private final AtomicInteger sequence = new AtomicInteger(1);

    public BookingService(Storage storage, HotelService hotelService) {
        this.storage = storage;
        this.hotelService = hotelService;
    }

    public void load() throws HotelException {
        bookings.addAll(storage.loadBookings());
    }

    /**
     * Books a room. Validation runs in a fixed order so every failure has one
     * clear message (this order is what the white-box test cases exercise).
     */
    public Booking createBooking(User guest, String roomId, LocalDate checkIn,
                                 LocalDate checkOut, int guests)
            throws RoomNotFoundException, ValidationException,
                   RoomNotAvailableException, HotelException {
        Room room = hotelService.findRoom(roomId);

        if (checkIn == null || checkOut == null) {
            throw new ValidationException("Check-in and check-out dates are required.");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ValidationException("Check-out must be after check-in.");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new ValidationException("Check-in cannot be in the past.");
        }
        if (guests < 1) {
            throw new ValidationException("At least 1 guest is required.");
        }
        if (guests > room.getCapacity()) {
            throw new ValidationException(
                    room.getName() + " sleeps up to " + room.getCapacity() + " guests.");
        }
        if (!room.isAvailable()) {
            throw new RoomNotAvailableException(
                    room.getName() + " is currently unavailable.");
        }
        if (!isRoomAvailable(room.getId(), checkIn, checkOut)) {
            throw new RoomNotAvailableException(
                    room.getName() + " is already booked for these dates.");
        }

        int nights = (int) java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        int total = nights * room.getPricePerNight();
        Booking booking = new Booking(newBookingId(), guest.getEmail(), room.getId(),
                room.getName(), checkIn, checkOut, guests, total,
                BookingStatus.CONFIRMED, Instant.now());
        bookings.add(booking);
        storage.saveBookings(bookings);
        return booking;
    }

    /** True when no CONFIRMED booking overlaps the requested range. */
    public boolean isRoomAvailable(String roomId, LocalDate checkIn, LocalDate checkOut) {
        for (Booking b : bookings) {
            if (b.getRoomId().equals(roomId) && b.blocksRange(checkIn, checkOut)) {
                return false;
            }
        }
        return true;
    }

    /** Rooms matching the filters that are also free for the whole stay. */
    public List<Room> searchAvailableRooms(RoomType type, LocalDate checkIn,
                                           LocalDate checkOut, int guests) {
        List<Room> matches = new ArrayList<>();
        for (Room r : hotelService.search(type, guests)) {
            if (!r.isAvailable()) {
                continue;
            }
            if (checkIn != null && checkOut != null
                    && !isRoomAvailable(r.getId(), checkIn, checkOut)) {
                continue;
            }
            matches.add(r);
        }
        return matches;
    }

    /** A guest cancels their own booking; an admin can cancel any booking. */
    public Booking cancelBooking(User user, String bookingId)
            throws BookingNotFoundException, ForbiddenException, ValidationException, HotelException {
        Booking booking = findBooking(bookingId);
        boolean own = booking.getGuestEmail().equalsIgnoreCase(user.getEmail());
        if (!own && !user.isAdmin()) {
            throw new ForbiddenException("You can only cancel your own bookings.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ValidationException("This booking is already cancelled.");
        }
        booking.cancel();
        storage.saveBookings(bookings);
        return booking;
    }

    public Booking findBooking(String id) throws BookingNotFoundException {
        for (Booking b : bookings) {
            if (b.getId().equalsIgnoreCase(String.valueOf(id).trim())) {
                return b;
            }
        }
        throw new BookingNotFoundException(String.valueOf(id));
    }

    public List<Booking> bookingsFor(User user) {
        List<Booking> mine = new ArrayList<>();
        for (Booking b : bookings) {
            if (b.getGuestEmail().equalsIgnoreCase(user.getEmail())) {
                mine.add(b);
            }
        }
        return mine;
    }

    public List<Booking> allBookings() {
        return new ArrayList<>(bookings);
    }

    /** Extra file handling: exports every booking to a CSV report file. */
    public Path exportBookingsCsv(Path targetFile) throws HotelException {
        try {
            Files.createDirectories(targetFile.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new HotelException("Could not create export directory", e);
        }
        try (PrintWriter out =
                     new PrintWriter(Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8))) {
            out.println("booking_id,guest_email,room,check_in,check_out,guests,total_egp,status");
            for (Booking b : bookings) {
                out.printf("%s,%s,%s,%s,%s,%d,%d,%s%n", b.getId(), b.getGuestEmail(),
                        b.getRoomName().replace(",", ";"), b.getCheckIn(), b.getCheckOut(),
                        b.getGuests(), b.getTotalPrice(), b.getStatus());
            }
        } catch (IOException e) {
            throw new HotelException("Could not export bookings to " + targetFile, e);
        }
        return targetFile;
    }

    private String newBookingId() {
        return "MH-" + Long.toString(System.currentTimeMillis(), 36)
                + "-" + sequence.getAndIncrement();
    }
}

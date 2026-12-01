package com.marvelhotel.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * A reservation of one room for a date range. The room name is copied onto
 * the booking so history stays readable even if the room is later renamed
 * or removed.
 */
public class Booking {

    private final String id;
    private final String guestEmail;
    private final String roomId;
    private final String roomName;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int guests;
    private final int totalPrice; // EGP, computed at booking time
    private BookingStatus status;
    private final Instant createdAt;

    public Booking(String id, String guestEmail, String roomId, String roomName,
                   LocalDate checkIn, LocalDate checkOut, int guests, int totalPrice,
                   BookingStatus status, Instant createdAt) {
        this.id = id;
        this.guestEmail = guestEmail;
        this.roomId = roomId;
        this.roomName = roomName;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.totalPrice = totalPrice;
        this.status = status;
        this.createdAt = createdAt;
    }

    /** Number of nights: check-in day counts, check-out day does not. */
    public int nights() {
        return (int) ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    /**
     * Two ranges overlap when each starts before the other ends. Back-to-back
     * stays (one checks out the day the next checks in) do NOT overlap.
     * Only CONFIRMED bookings block a room.
     */
    public boolean blocksRange(LocalDate in, LocalDate out) {
        return status == BookingStatus.CONFIRMED
                && checkIn.isBefore(out)
                && in.isBefore(checkOut);
    }

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
    }

    public String getId() {
        return id;
    }

    public String getGuestEmail() {
        return guestEmail;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public int getGuests() {
        return guests;
    }

    public int getTotalPrice() {
        return totalPrice;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** One-line summary for lists, in the same shape as the web site prints it. */
    public String describe() {
        return String.format("%s | %s | %s | %s to %s (%d nights, %d guests) | %,d EGP",
                status, roomName, id, checkIn, checkOut, nights(), guests, totalPrice);
    }
}

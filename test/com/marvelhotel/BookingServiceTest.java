package com.marvelhotel;

import com.marvelhotel.exceptions.BookingNotFoundException;
import com.marvelhotel.exceptions.ForbiddenException;
import com.marvelhotel.exceptions.RoomNotAvailableException;
import com.marvelhotel.exceptions.RoomNotFoundException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.BookingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * White-box unit tests for BookingService.
 * Covers every branch of createBooking's validation chain and the full
 * overlap decision table for Booking.blocksRange (see docs/Manual-Test-Cases.md).
 */
class BookingServiceTest {

    @TempDir
    Path tempDir;

    private static final LocalDate IN = LocalDate.now().plusDays(10);
    private static final LocalDate OUT = LocalDate.now().plusDays(13); // 3 nights

    // ----- happy path -----

    @Test
    void bookingComputesNightsAndTotal() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        Booking b = f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertEquals(3, b.nights());
        assertEquals(3 * 3200, b.getTotalPrice()); // Stark Tower Suite = 3200/night
        assertTrue(b.getId().startsWith("MH-"));
    }

    // ----- date branches -----

    @Test
    void rejectsCheckOutBeforeCheckIn() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", OUT, IN, 2));
    }

    @Test
    void rejectsSameDayCheckOut() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", IN, IN, 2));
    }

    @Test
    void rejectsCheckInInThePast() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101",
                        LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), 2));
    }

    @Test
    void rejectsNullDates() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", null, OUT, 2));
    }

    // ----- guest-count branches -----

    @Test
    void rejectsZeroGuests() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 0));
    }

    @Test
    void rejectsMoreGuestsThanCapacity() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        ValidationException e = assertThrows(ValidationException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 3)); // R101 sleeps 2
        assertTrue(e.getMessage().contains("2"));
    }

    @Test
    void acceptsExactlyFullCapacity() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        Booking b = f.bookingService.createBooking(f.guest(), "R103", IN, OUT, 4); // Asgard sleeps 4
        assertEquals(4, b.getGuests());
    }

    // ----- room state branches -----

    @Test
    void rejectsUnknownRoom() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(RoomNotFoundException.class, () ->
                f.bookingService.createBooking(f.guest(), "R999", IN, OUT, 2));
    }

    @Test
    void rejectsRoomDisabledByAdmin() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.hotelService.setAvailability("R101", false);
        assertThrows(RoomNotAvailableException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2));
    }

    // ----- overlap decision table (blocksRange) -----

    @Test
    void rejectsExactSameDates() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        assertThrows(RoomNotAvailableException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2));
    }

    @Test
    void rejectsPartialOverlapAtStart() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        assertThrows(RoomNotAvailableException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101",
                        IN.minusDays(2), IN.plusDays(1), 2));
    }

    @Test
    void rejectsPartialOverlapAtEnd() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        assertThrows(RoomNotAvailableException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101",
                        OUT.minusDays(1), OUT.plusDays(2), 2));
    }

    @Test
    void rejectsRangeInsideExistingBooking() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        assertThrows(RoomNotAvailableException.class, () ->
                f.bookingService.createBooking(f.guest(), "R101",
                        IN.plusDays(1), OUT.minusDays(1), 2));
    }

    @Test
    void allowsBackToBackStays() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        // one guest checks out exactly when the next checks in: no overlap
        Booking next = f.bookingService.createBooking(f.guest(), "R101",
                OUT, OUT.plusDays(2), 2);
        assertEquals(BookingStatus.CONFIRMED, next.getStatus());
    }

    @Test
    void cancelledBookingFreesTheRoom() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var guest = f.guest();
        Booking b = f.bookingService.createBooking(guest, "R101", IN, OUT, 2);
        f.bookingService.cancelBooking(guest, b.getId());
        Booking again = f.bookingService.createBooking(guest, "R101", IN, OUT, 2);
        assertEquals(BookingStatus.CONFIRMED, again.getStatus());
    }

    @Test
    void overlapOnlyBlocksTheSameRoom() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        // same dates, different room: fine
        Booking other = f.bookingService.createBooking(f.guest(), "R102", IN, OUT, 2);
        assertEquals("R102", other.getRoomId());
    }

    // ----- cancellation rules -----

    @Test
    void guestCannotCancelSomeoneElsesBooking() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        Booking b = f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        var other = f.authService.register("Mysterio", "quentin@beck.test", "Illusion1");
        assertThrows(ForbiddenException.class, () ->
                f.bookingService.cancelBooking(other, b.getId()));
    }

    @Test
    void adminCanCancelAnyBooking() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        Booking b = f.bookingService.createBooking(f.guest(), "R101", IN, OUT, 2);
        Booking cancelled = f.bookingService.cancelBooking(f.admin(), b.getId());
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void cancellingTwiceIsRejected() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var guest = f.guest();
        Booking b = f.bookingService.createBooking(guest, "R101", IN, OUT, 2);
        f.bookingService.cancelBooking(guest, b.getId());
        assertThrows(ValidationException.class, () ->
                f.bookingService.cancelBooking(guest, b.getId()));
    }

    @Test
    void cancellingUnknownBookingIsRejected() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        assertThrows(BookingNotFoundException.class, () ->
                f.bookingService.cancelBooking(f.guest(), "MH-nope"));
    }

    @Test
    void bookingsForReturnsOnlyOwnBookings() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var guest = f.guest();
        var other = f.authService.register("Wanda", "wanda@maximoff.test", "Chaos123");
        f.bookingService.createBooking(guest, "R101", IN, OUT, 2);
        f.bookingService.createBooking(other, "R102", IN, OUT, 2);
        assertEquals(1, f.bookingService.bookingsFor(guest).size());
        assertEquals(2, f.bookingService.allBookings().size());
    }
}

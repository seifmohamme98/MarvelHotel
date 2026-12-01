package com.marvelhotel;

import com.marvelhotel.model.Booking;
import com.marvelhotel.model.BookingStatus;
import com.marvelhotel.storage.CsvStorage;
import com.marvelhotel.storage.SQLiteStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Data must survive a restart: save through one storage instance, load through
 * a fresh one, and expect identical state. Runs against BOTH storage backends.
 */
class StorageRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void csvStorageSurvivesRestart() throws Exception {
        TestFixture f = new TestFixture(tempDir);
        var guest = f.guest();
        LocalDate in = LocalDate.now().plusDays(10);
        Booking b = f.bookingService.createBooking(guest, "R105", in, in.plusDays(2), 1);

        // new services over the same directory simulate an app restart
        TestFixture restarted = new TestFixture(tempDir);
        assertEquals(7, restarted.hotelService.listRooms().size());
        Booking loaded = restarted.bookingService.findBooking(b.getId());
        assertEquals(BookingStatus.CONFIRMED, loaded.getStatus());
        assertEquals(2 * 2200, loaded.getTotalPrice()); // Widow's Hideout
        assertEquals(guest.getEmail(), loaded.getGuestEmail());
    }

    @Test
    void sqliteStorageSurvivesRestart() throws Exception {
        Path dbDir = tempDir.resolve("db");
        SQLiteStorage storage = new SQLiteStorage(dbDir.resolve("marvelhotel.db"));
        storage.init();
        var hotels = new com.marvelhotel.service.HotelService(storage);
        var auth = new com.marvelhotel.service.AuthService(storage);
        var bookings = new com.marvelhotel.service.BookingService(storage, hotels);
        hotels.load();
        auth.load();
        bookings.load();
        hotels.seedIfEmpty();
        auth.seedIfEmpty();

        var guest = auth.login("guest@marvel.test", "Hero123!");
        LocalDate in = LocalDate.now().plusDays(30);
        Booking b = bookings.createBooking(guest, "R106", in, in.plusDays(3), 3);

        SQLiteStorage storage2 = new SQLiteStorage(dbDir.resolve("marvelhotel.db"));
        storage2.init();
        var hotels2 = new com.marvelhotel.service.HotelService(storage2);
        var bookings2 = new com.marvelhotel.service.BookingService(storage2, hotels2);
        hotels2.load();
        bookings2.load();

        assertEquals(7, hotels2.listRooms().size());
        assertEquals(3 * 3500, bookings2.findBooking(b.getId()).getTotalPrice()); // Wakanda
    }
}

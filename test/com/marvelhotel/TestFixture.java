package com.marvelhotel;

import com.marvelhotel.model.User;
import com.marvelhotel.service.AuthService;
import com.marvelhotel.service.BookingService;
import com.marvelhotel.service.HotelService;
import com.marvelhotel.storage.CsvStorage;
import com.marvelhotel.storage.Storage;

import java.nio.file.Path;

/**
 * Builds fresh services over a throwaway CSV store in a temp directory,
 * so every test starts from the seeded catalog and nothing leaks between tests.
 */
public class TestFixture {

    public final HotelService hotelService;
    public final AuthService authService;
    public final BookingService bookingService;

    public TestFixture(Path tempDir) throws Exception {
        Storage storage = new CsvStorage(tempDir);
        storage.init();
        hotelService = new HotelService(storage);
        authService = new AuthService(storage);
        bookingService = new BookingService(storage, hotelService);
        hotelService.load();
        authService.load();
        bookingService.load();
        hotelService.seedIfEmpty();
        authService.seedIfEmpty();
    }

    public User guest() throws Exception {
        return authService.login("guest@marvel.test", "Hero123!");
    }

    public User admin() throws Exception {
        return authService.login("admin@marvel.test", "Assemble123!");
    }
}

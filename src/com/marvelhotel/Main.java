package com.marvelhotel;

import com.marvelhotel.api.ApiServer;
import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.service.AuthService;
import com.marvelhotel.service.BookingService;
import com.marvelhotel.service.HotelService;
import com.marvelhotel.storage.CsvStorage;
import com.marvelhotel.storage.SQLiteStorage;
import com.marvelhotel.storage.Storage;

import java.nio.file.Path;

/**
 * Entry point.
 *
 *   java com.marvelhotel.Main                     interactive console, SQLite storage
 *   java com.marvelhotel.Main --storage csv       interactive console, CSV file storage
 *   java com.marvelhotel.Main --api 8080          REST API for the Postman collection
 *   java com.marvelhotel.Main --data DIR          choose where data lives
 */
public class Main {

    public static void main(String[] args) throws Exception {
        boolean apiMode = false;
        int port = 8080;
        String storageKind = "sqlite";
        Path dataDir = Path.of("data");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--api":
                    apiMode = true;
                    if (i + 1 < args.length && args[i + 1].matches("\\d+")) {
                        port = Integer.parseInt(args[++i]);
                    }
                    break;
                case "--storage":
                    storageKind = args[++i];
                    break;
                case "--data":
                    dataDir = Path.of(args[++i]);
                    break;
                default:
                    System.err.println("Unknown argument: " + args[i]);
                    System.exit(2);
            }
        }

        Storage storage = storageKind.equalsIgnoreCase("csv")
                ? new CsvStorage(dataDir)
                : new SQLiteStorage(dataDir.resolve("marvelhotel.db"));

        HotelService hotelService = new HotelService(storage);
        AuthService authService = new AuthService(storage);
        BookingService bookingService = new BookingService(storage, hotelService);

        try {
            storage.init();
            hotelService.load();
            authService.load();
            bookingService.load();
            hotelService.seedIfEmpty();
            authService.seedIfEmpty();
        } catch (HotelException e) {
            System.err.println("Could not start: " + e.getMessage());
            System.exit(1);
        }

        if (apiMode) {
            // The same process serves the web site from web/ when it exists,
            // so the UI and the API share one origin and one database.
            new ApiServer(port, hotelService, authService, bookingService,
                    Path.of("web")).start();
        } else {
            new ConsoleApp(hotelService, authService, bookingService, storage).run();
        }
    }
}

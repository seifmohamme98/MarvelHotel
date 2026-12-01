package com.marvelhotel;

import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.Hero;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.RoomType;
import com.marvelhotel.model.User;
import com.marvelhotel.service.AuthService;
import com.marvelhotel.service.BookingService;
import com.marvelhotel.service.HotelService;
import com.marvelhotel.storage.Storage;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive console menu. All errors are caught and shown as friendly
 * messages; the app never dies on bad input.
 */
public class ConsoleApp {

    private final HotelService hotelService;
    private final AuthService authService;
    private final BookingService bookingService;
    private final Storage storage;
    private final Scanner in = new Scanner(System.in);
    private User currentUser;

    public ConsoleApp(HotelService hotelService, AuthService authService,
                      BookingService bookingService, Storage storage) {
        this.hotelService = hotelService;
        this.authService = authService;
        this.bookingService = bookingService;
        this.storage = storage;
    }

    public void run() {
        banner();
        boolean running = true;
        while (running) {
            try {
                running = menuOnce();
            } catch (java.util.NoSuchElementException eof) {
                running = false; // stdin closed (Ctrl+D / piped input ended)
            } catch (HotelException e) {
                System.out.println("  ! " + e.getMessage());
            } catch (Exception e) {
                System.out.println("  ! Something went wrong: " + e.getMessage());
            }
        }
        System.out.println("Goodbye. Excelsior!");
    }

    private void banner() {
        System.out.println();
        System.out.println("  ============================================================");
        System.out.println("   MARVEL HOTEL - Cairo");
        System.out.println("   Seven heroes. One extraordinary stay.");
        System.out.println("  ============================================================");
        System.out.println("  Storage: " + storage.describe());
        System.out.println("  Demo guest: guest@marvel.test / Hero123!");
        System.out.println("  Demo admin: admin@marvel.test / Assemble123!");
    }

    private boolean menuOnce() throws HotelException {
        System.out.println();
        if (currentUser == null) {
            System.out.println("  1) Browse rooms    2) Search availability    3) Sign in    4) Register    0) Exit");
        } else if (currentUser.isAdmin()) {
            System.out.println("  Signed in as " + currentUser.getName() + " (ADMIN)");
            System.out.println("  1) Browse rooms    2) Search availability    5) All bookings");
            System.out.println("  6) Add room        7) Change price           8) Toggle availability");
            System.out.println("  9) Cancel booking  E) Export bookings CSV    L) Sign out    0) Exit");
        } else {
            System.out.println("  Signed in as " + currentUser.getName());
            System.out.println("  1) Browse rooms    2) Search availability    3) Book a room");
            System.out.println("  5) My bookings     9) Cancel booking         L) Sign out    0) Exit");
        }
        System.out.print("  > ");
        String choice = in.nextLine().trim().toUpperCase();
        switch (choice) {
            case "0":
                return false;
            case "1":
                browseRooms();
                break;
            case "2":
                search();
                break;
            case "3":
                if (currentUser == null) {
                    signIn();
                } else {
                    bookRoom();
                }
                break;
            case "4":
                register();
                break;
            case "5":
                listBookings();
                break;
            case "6":
                adminOnly();
                addRoom();
                break;
            case "7":
                adminOnly();
                changePrice();
                break;
            case "8":
                adminOnly();
                toggleAvailability();
                break;
            case "9":
                cancelBooking();
                break;
            case "E":
                adminOnly();
                export();
                break;
            case "L":
                currentUser = null;
                System.out.println("  Signed out.");
                break;
            default:
                System.out.println("  Unknown choice.");
        }
        return true;
    }

    // ---------- guest actions ----------

    private void browseRooms() {
        System.out.println();
        for (Room r : hotelService.listRooms()) {
            System.out.println("  " + r.describe());
        }
    }

    private void search() throws HotelException {
        System.out.print("  Type (Standard/Deluxe/Suite or Enter for any): ");
        String typeText = in.nextLine().trim();
        RoomType type = typeText.isEmpty() ? null : RoomType.fromLabel(typeText);
        LocalDate checkIn = readDate("  Check-in (YYYY-MM-DD): ");
        LocalDate checkOut = readDate("  Check-out (YYYY-MM-DD): ");
        int guests = readInt("  Guests: ");
        List<Room> rooms = bookingService.searchAvailableRooms(type, checkIn, checkOut, guests);
        if (rooms.isEmpty()) {
            System.out.println("  No rooms match. Try other dates or fewer guests.");
            return;
        }
        System.out.println("  " + rooms.size() + " room(s) free for those dates:");
        for (Room r : rooms) {
            System.out.println("  " + r.describe());
        }
    }

    private void signIn() {
        try {
            System.out.print("  Email: ");
            String email = in.nextLine();
            System.out.print("  Password: ");
            String password = in.nextLine();
            currentUser = authService.login(email, password);
            System.out.println("  " + currentUser.welcomeLine() + " (" + currentUser.getEmail() + ")");
        } catch (HotelException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void register() {
        try {
            System.out.print("  Name: ");
            String name = in.nextLine();
            System.out.print("  Email: ");
            String email = in.nextLine();
            System.out.print("  Password (min 6 chars): ");
            String password = in.nextLine();
            currentUser = authService.register(name, email, password);
            System.out.println("  Account created and signed in. " + currentUser.welcomeLine());
        } catch (HotelException e) {
            System.out.println("  ! " + e.getMessage());
        }
    }

    private void bookRoom() throws HotelException {
        if (currentUser == null) {
            System.out.println("  Sign in first.");
            return;
        }
        browseRooms();
        System.out.print("  Room id (e.g. R101): ");
        String roomId = in.nextLine().trim();
        LocalDate checkIn = readDate("  Check-in (YYYY-MM-DD): ");
        LocalDate checkOut = readDate("  Check-out (YYYY-MM-DD): ");
        int guests = readInt("  Guests: ");
        Booking b = bookingService.createBooking(currentUser, roomId, checkIn, checkOut, guests);
        System.out.println("  Booking confirmed! Demo only, no payment taken.");
        System.out.println("  " + b.describe());
    }

    private void listBookings() {
        if (currentUser == null) {
            System.out.println("  Sign in first.");
            return;
        }
        List<Booking> list = currentUser.isAdmin()
                ? bookingService.allBookings()
                : bookingService.bookingsFor(currentUser);
        if (list.isEmpty()) {
            System.out.println("  No bookings yet.");
            return;
        }
        for (Booking b : list) {
            System.out.println("  " + b.describe());
        }
    }

    private void cancelBooking() throws HotelException {
        if (currentUser == null) {
            System.out.println("  Sign in first.");
            return;
        }
        listBookings();
        System.out.print("  Booking id to cancel: ");
        String id = in.nextLine().trim();
        Booking b = bookingService.cancelBooking(currentUser, id);
        System.out.println("  Cancelled: " + b.describe());
    }

    // ---------- admin actions ----------

    private void adminOnly() throws HotelException {
        if (currentUser == null || !currentUser.isAdmin()) {
            throw new HotelException("Admin access required. Sign in as admin first.");
        }
    }

    private void addRoom() throws HotelException {
        System.out.print("  Name: ");
        String name = in.nextLine();
        System.out.print("  Type (Standard/Deluxe/Suite): ");
        RoomType type = RoomType.fromLabel(in.nextLine());
        int price = readInt("  Price per night (EGP): ");
        int capacity = readInt("  Capacity (1-4): ");
        System.out.print("  Hero (iron/captain/thor/hulk/widow/panther/spider): ");
        Hero hero = Hero.fromKey(in.nextLine());
        Room room = hotelService.addRoom(name, type, price, capacity, hero);
        System.out.println("  Added " + room.describe());
    }

    private void changePrice() throws HotelException {
        browseRooms();
        System.out.print("  Room id: ");
        String id = in.nextLine().trim();
        int price = readInt("  New price per night (EGP): ");
        System.out.println("  Updated: " + hotelService.updatePrice(id, price).describe());
    }

    private void toggleAvailability() throws HotelException {
        browseRooms();
        System.out.print("  Room id: ");
        String id = in.nextLine().trim();
        Room room = hotelService.findRoom(id);
        System.out.println("  Updated: " + hotelService.setAvailability(id, !room.isAvailable()).describe());
    }

    private void export() throws HotelException {
        Path target = Path.of("data", "bookings-export.csv");
        System.out.println("  Exported to " + bookingService.exportBookingsCsv(target).toAbsolutePath());
    }

    // ---------- input helpers ----------

    private LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalDate.parse(in.nextLine().trim());
            } catch (DateTimeParseException e) {
                System.out.println("  ! Use the YYYY-MM-DD format.");
            }
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(in.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("  ! A whole number, please.");
            }
        }
    }
}

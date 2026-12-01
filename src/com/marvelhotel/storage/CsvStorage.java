package com.marvelhotel.storage;

import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.model.Admin;
import com.marvelhotel.model.Booking;
import com.marvelhotel.model.BookingStatus;
import com.marvelhotel.model.Guest;
import com.marvelhotel.model.Hero;
import com.marvelhotel.model.Role;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.RoomType;
import com.marvelhotel.model.User;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * File-based storage: one CSV file per entity under a data directory.
 * Kept deliberately simple: every save rewrites the whole file.
 */
public class CsvStorage implements Storage {

    private final Path dir;

    public CsvStorage(Path dir) {
        this.dir = dir;
    }

    @Override
    public void init() throws HotelException {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new HotelException("Could not create data directory " + dir, e);
        }
    }

    private Path roomsFile() {
        return dir.resolve("rooms.csv");
    }

    private Path usersFile() {
        return dir.resolve("users.csv");
    }

    private Path bookingsFile() {
        return dir.resolve("bookings.csv");
    }

    // ---------- load ----------

    @Override
    public List<Room> loadRooms() throws HotelException {
        List<Room> rooms = new ArrayList<>();
        for (String[] f : readRows(roomsFile())) {
            rooms.add(new Room(f[0], f[1], RoomType.fromLabel(f[2]), Integer.parseInt(f[3]),
                    Integer.parseInt(f[4]), Boolean.parseBoolean(f[5]), Hero.fromKey(f[6])));
        }
        return rooms;
    }

    @Override
    public List<User> loadUsers() throws HotelException {
        List<User> users = new ArrayList<>();
        for (String[] f : readRows(usersFile())) {
            if (Role.ADMIN.name().equals(f[4])) {
                users.add(new Admin(f[0], f[1], f[2], f[3]));
            } else {
                users.add(new Guest(f[0], f[1], f[2], f[3]));
            }
        }
        return users;
    }

    @Override
    public List<Booking> loadBookings() throws HotelException {
        List<Booking> bookings = new ArrayList<>();
        for (String[] f : readRows(bookingsFile())) {
            bookings.add(new Booking(f[0], f[1], f[2], f[3],
                    LocalDate.parse(f[4]), LocalDate.parse(f[5]),
                    Integer.parseInt(f[6]), Integer.parseInt(f[7]),
                    BookingStatus.valueOf(f[8]), Instant.parse(f[9])));
        }
        return bookings;
    }

    // ---------- save ----------

    @Override
    public void saveRooms(Collection<Room> rooms) throws HotelException {
        List<String[]> rows = new ArrayList<>();
        for (Room r : rooms) {
            rows.add(new String[]{r.getId(), r.getName(), r.getType().label(),
                    String.valueOf(r.getPricePerNight()), String.valueOf(r.getCapacity()),
                    String.valueOf(r.isAvailable()), r.getHero().key()});
        }
        writeRows(roomsFile(), rows);
    }

    @Override
    public void saveUsers(Collection<User> users) throws HotelException {
        List<String[]> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(new String[]{u.getId(), u.getName(), u.getEmail(),
                    u.getPasswordHash(), u.role().name()});
        }
        writeRows(usersFile(), rows);
    }

    @Override
    public void saveBookings(Collection<Booking> bookings) throws HotelException {
        List<String[]> rows = new ArrayList<>();
        for (Booking b : bookings) {
            rows.add(new String[]{b.getId(), b.getGuestEmail(), b.getRoomId(), b.getRoomName(),
                    b.getCheckIn().toString(), b.getCheckOut().toString(),
                    String.valueOf(b.getGuests()), String.valueOf(b.getTotalPrice()),
                    b.getStatus().name(), b.getCreatedAt().toString()});
        }
        writeRows(bookingsFile(), rows);
    }

    @Override
    public String describe() {
        return "CSV files in " + dir.toAbsolutePath();
    }

    // ---------- tiny CSV codec (comma separated, quotes doubled) ----------

    static List<String[]> readRows(Path file) throws HotelException {
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.isEmpty()) {
                    rows.add(split(line));
                }
            }
        } catch (IOException e) {
            throw new HotelException("Could not read " + file, e);
        }
        return rows;
    }

    static void writeRows(Path file, List<String[]> rows) throws HotelException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            for (String[] row : rows) {
                out.println(join(row));
            }
        } catch (IOException e) {
            throw new HotelException("Could not write " + file, e);
        }
    }

    static String join(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String f = fields[i];
            if (f.contains(",") || f.contains("\"") || f.contains("\n")) {
                sb.append('"').append(f.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(f);
            }
        }
        return sb.toString();
    }

    static String[] split(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }
}

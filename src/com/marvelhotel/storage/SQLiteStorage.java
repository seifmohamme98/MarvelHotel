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

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Database storage using SQLite over JDBC. Needs sqlite-jdbc on the classpath
 * (bundled in lib/). Every save runs inside a transaction so a crash mid-save
 * never leaves the tables half-written.
 */
public class SQLiteStorage implements Storage {

    private final Path dbFile;

    public SQLiteStorage(Path dbFile) {
        this.dbFile = dbFile;
    }

    private String url() {
        return "jdbc:sqlite:" + dbFile.toAbsolutePath();
    }

    private Connection connect() throws HotelException {
        try {
            return DriverManager.getConnection(url());
        } catch (SQLException e) {
            throw new HotelException("Could not open database " + dbFile, e);
        }
    }

    @Override
    public void init() throws HotelException {
        try {
            java.nio.file.Files.createDirectories(dbFile.toAbsolutePath().getParent());
        } catch (Exception e) {
            throw new HotelException("Could not create data directory for " + dbFile, e);
        }
        String ddl =
                "CREATE TABLE IF NOT EXISTS rooms ("
                        + "id TEXT PRIMARY KEY, name TEXT NOT NULL, type TEXT NOT NULL,"
                        + "price INTEGER NOT NULL, capacity INTEGER NOT NULL,"
                        + "available INTEGER NOT NULL, hero TEXT NOT NULL);"
                        + "CREATE TABLE IF NOT EXISTS users ("
                        + "id TEXT PRIMARY KEY, name TEXT NOT NULL, email TEXT NOT NULL UNIQUE,"
                        + "password_hash TEXT NOT NULL, role TEXT NOT NULL);"
                        + "CREATE TABLE IF NOT EXISTS bookings ("
                        + "id TEXT PRIMARY KEY, guest_email TEXT NOT NULL, room_id TEXT NOT NULL,"
                        + "room_name TEXT NOT NULL, check_in TEXT NOT NULL, check_out TEXT NOT NULL,"
                        + "guests INTEGER NOT NULL, total INTEGER NOT NULL,"
                        + "status TEXT NOT NULL, created_at TEXT NOT NULL);";
        try (Connection c = connect(); Statement st = c.createStatement()) {
            for (String stmt : ddl.split(";")) {
                if (!stmt.trim().isEmpty()) {
                    st.execute(stmt);
                }
            }
        } catch (SQLException e) {
            throw new HotelException("Could not create database schema", e);
        }
    }

    @Override
    public List<Room> loadRooms() throws HotelException {
        List<Room> rooms = new ArrayList<>();
        try (Connection c = connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM rooms ORDER BY id")) {
            while (rs.next()) {
                rooms.add(new Room(rs.getString("id"), rs.getString("name"),
                        RoomType.fromLabel(rs.getString("type")), rs.getInt("price"),
                        rs.getInt("capacity"), rs.getInt("available") == 1,
                        Hero.fromKey(rs.getString("hero"))));
            }
        } catch (SQLException e) {
            throw new HotelException("Could not load rooms", e);
        }
        return rooms;
    }

    @Override
    public List<User> loadUsers() throws HotelException {
        List<User> users = new ArrayList<>();
        try (Connection c = connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY email")) {
            while (rs.next()) {
                if (Role.ADMIN.name().equals(rs.getString("role"))) {
                    users.add(new Admin(rs.getString("id"), rs.getString("name"),
                            rs.getString("email"), rs.getString("password_hash")));
                } else {
                    users.add(new Guest(rs.getString("id"), rs.getString("name"),
                            rs.getString("email"), rs.getString("password_hash")));
                }
            }
        } catch (SQLException e) {
            throw new HotelException("Could not load users", e);
        }
        return users;
    }

    @Override
    public List<Booking> loadBookings() throws HotelException {
        List<Booking> bookings = new ArrayList<>();
        try (Connection c = connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM bookings ORDER BY created_at")) {
            while (rs.next()) {
                bookings.add(new Booking(rs.getString("id"), rs.getString("guest_email"),
                        rs.getString("room_id"), rs.getString("room_name"),
                        LocalDate.parse(rs.getString("check_in")),
                        LocalDate.parse(rs.getString("check_out")),
                        rs.getInt("guests"), rs.getInt("total"),
                        BookingStatus.valueOf(rs.getString("status")),
                        Instant.parse(rs.getString("created_at"))));
            }
        } catch (SQLException e) {
            throw new HotelException("Could not load bookings", e);
        }
        return bookings;
    }

    @Override
    public void saveRooms(Collection<Room> rooms) throws HotelException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO rooms VALUES (?,?,?,?,?,?,?)")) {
                st.executeUpdate("DELETE FROM rooms");
                for (Room r : rooms) {
                    ps.setString(1, r.getId());
                    ps.setString(2, r.getName());
                    ps.setString(3, r.getType().label());
                    ps.setInt(4, r.getPricePerNight());
                    ps.setInt(5, r.getCapacity());
                    ps.setInt(6, r.isAvailable() ? 1 : 0);
                    ps.setString(7, r.getHero().key());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new HotelException("Could not save rooms", e);
        }
    }

    @Override
    public void saveUsers(Collection<User> users) throws HotelException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO users VALUES (?,?,?,?,?)")) {
                st.executeUpdate("DELETE FROM users");
                for (User u : users) {
                    ps.setString(1, u.getId());
                    ps.setString(2, u.getName());
                    ps.setString(3, u.getEmail());
                    ps.setString(4, u.getPasswordHash());
                    ps.setString(5, u.role().name());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new HotelException("Could not save users", e);
        }
    }

    @Override
    public void saveBookings(Collection<Booking> bookings) throws HotelException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement();
                 PreparedStatement ps = c.prepareStatement(
                         "INSERT INTO bookings VALUES (?,?,?,?,?,?,?,?,?,?)")) {
                st.executeUpdate("DELETE FROM bookings");
                for (Booking b : bookings) {
                    ps.setString(1, b.getId());
                    ps.setString(2, b.getGuestEmail());
                    ps.setString(3, b.getRoomId());
                    ps.setString(4, b.getRoomName());
                    ps.setString(5, b.getCheckIn().toString());
                    ps.setString(6, b.getCheckOut().toString());
                    ps.setInt(7, b.getGuests());
                    ps.setInt(8, b.getTotalPrice());
                    ps.setString(9, b.getStatus().name());
                    ps.setString(10, b.getCreatedAt().toString());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new HotelException("Could not save bookings", e);
        }
    }

    @Override
    public String describe() {
        return "SQLite database " + dbFile.toAbsolutePath();
    }
}

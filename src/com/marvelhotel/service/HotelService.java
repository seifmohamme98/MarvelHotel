package com.marvelhotel.service;

import com.marvelhotel.exceptions.HotelException;
import com.marvelhotel.exceptions.RoomNotFoundException;
import com.marvelhotel.exceptions.ValidationException;
import com.marvelhotel.model.Hero;
import com.marvelhotel.model.Room;
import com.marvelhotel.model.RoomType;
import com.marvelhotel.storage.Storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The room catalog. Rooms live in a LinkedHashMap (a collection) so lookups
 * by id are O(1) while listing order stays stable. Date overlap is handled
 * by {@link BookingService}; this class owns the rooms themselves.
 */
public class HotelService {

    private final Storage storage;
    private final Map<String, Room> rooms = new LinkedHashMap<>();

    public HotelService(Storage storage) {
        this.storage = storage;
    }

    public void load() throws HotelException {
        for (Room r : storage.loadRooms()) {
            rooms.put(r.getId(), r);
        }
    }

    /** Seeds the seven hero rooms from the web site on first run. */
    public void seedIfEmpty() throws HotelException {
        if (!rooms.isEmpty()) {
            return;
        }
        addSeed("R101", "Stark Tower Suite", RoomType.SUITE, 3200, 2, Hero.IRON_MAN);
        addSeed("R102", "Captain's Quarters", RoomType.DELUXE, 2400, 2, Hero.CAPTAIN_AMERICA);
        addSeed("R103", "Asgard Sky Suite", RoomType.SUITE, 3800, 4, Hero.THOR);
        addSeed("R104", "Gamma Garden Room", RoomType.STANDARD, 1600, 2, Hero.HULK);
        addSeed("R105", "Widow's Hideout", RoomType.DELUXE, 2200, 2, Hero.BLACK_WIDOW);
        addSeed("R106", "Wakanda Royal Room", RoomType.SUITE, 3500, 3, Hero.BLACK_PANTHER);
        addSeed("R107", "Friendly Neighborhood Suite", RoomType.SUITE, 2900, 2, Hero.SPIDER_MAN);
        persist();
    }

    private void addSeed(String id, String name, RoomType type, int price, int capacity, Hero hero) {
        rooms.put(id, new Room(id, name, type, price, capacity, true, hero));
    }

    public List<Room> listRooms() {
        return new ArrayList<>(rooms.values());
    }

    public Room findRoom(String id) throws RoomNotFoundException {
        Room room = id == null ? null : rooms.get(id.trim().toUpperCase());
        if (room == null) {
            throw new RoomNotFoundException(String.valueOf(id));
        }
        return room;
    }

    /** Filters the catalog by type and guest count (dates are BookingService's job). */
    public List<Room> search(RoomType type, int guests) {
        List<Room> matches = new ArrayList<>();
        for (Room r : rooms.values()) {
            if (type != null && r.getType() != type) {
                continue;
            }
            if (guests > r.getCapacity()) {
                continue;
            }
            matches.add(r);
        }
        return matches;
    }

    // ---------- admin operations ----------

    public Room addRoom(String name, RoomType type, int pricePerNight, int capacity, Hero hero)
            throws ValidationException, HotelException {
        validateRoomFields(name, pricePerNight, capacity);
        String id = nextRoomId();
        Room room = new Room(id, name.trim(), type, pricePerNight, capacity, true, hero);
        rooms.put(id, room);
        persist();
        return room;
    }

    public Room updatePrice(String roomId, int newPrice)
            throws RoomNotFoundException, ValidationException, HotelException {
        if (newPrice <= 0) {
            throw new ValidationException("Price must be positive.");
        }
        Room room = findRoom(roomId);
        room.setPricePerNight(newPrice);
        persist();
        return room;
    }

    public Room setCapacity(String roomId, int capacity)
            throws RoomNotFoundException, ValidationException, HotelException {
        if (capacity < 1 || capacity > 4) {
            throw new ValidationException("Capacity must be between 1 and 4 guests.");
        }
        Room room = findRoom(roomId);
        room.setCapacity(capacity);
        persist();
        return room;
    }

    public Room setAvailability(String roomId, boolean available)
            throws RoomNotFoundException, HotelException {
        Room room = findRoom(roomId);
        room.setAvailable(available);
        persist();
        return room;
    }

    private void validateRoomFields(String name, int price, int capacity)
            throws ValidationException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException("Room name is required.");
        }
        if (price <= 0) {
            throw new ValidationException("Price must be positive.");
        }
        if (capacity < 1 || capacity > 4) {
            throw new ValidationException("Capacity must be between 1 and 4 guests.");
        }
    }

    private String nextRoomId() {
        int max = 100;
        for (String id : rooms.keySet()) {
            if (id.matches("R\\d+")) {
                max = Math.max(max, Integer.parseInt(id.substring(1)));
            }
        }
        return "R" + (max + 1);
    }

    private void persist() throws HotelException {
        storage.saveRooms(rooms.values());
    }
}

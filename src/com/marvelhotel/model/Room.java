package com.marvelhotel.model;

/**
 * A hotel room. Rooms are seeded with the same seven hero-themed rooms as the
 * Marvel Hotel web site, so the console app, the API and the site tell one story.
 */
public class Room {

    private final String id;
    private String name;
    private RoomType type;
    private int pricePerNight; // EGP
    private int capacity;      // max guests
    private boolean available; // admin can take a room off the market
    private Hero hero;

    public Room(String id, String name, RoomType type, int pricePerNight, int capacity,
                boolean available, Hero hero) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.pricePerNight = pricePerNight;
        this.capacity = capacity;
        this.available = available;
        this.hero = hero;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public RoomType getType() {
        return type;
    }

    public void setType(RoomType type) {
        this.type = type;
    }

    public int getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(int pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public Hero getHero() {
        return hero;
    }

    public void setHero(Hero hero) {
        this.hero = hero;
    }

    /** One-line, hero-colored description for the console. */
    public String describe() {
        String flag = available ? "" : "  [UNAVAILABLE]";
        return String.format("%s%s%s | %-4s | %-28s | %,6d EGP/night | sleeps %d%s",
                hero.ansiColor(), hero.displayName(), Hero.RESET,
                id, name, pricePerNight, capacity, flag);
    }

    @Override
    public String toString() {
        return id + " " + name + " (" + type.label() + ")";
    }
}

package com.marvelhotel.model;

/** Room categories offered by the hotel. */
public enum RoomType {
    STANDARD("Standard"),
    DELUXE("Deluxe"),
    SUITE("Suite");

    private final String label;

    RoomType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Parses a label such as "Suite" (case-insensitive). */
    public static RoomType fromLabel(String text) {
        for (RoomType t : values()) {
            if (t.label.equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown room type: " + text);
    }
}

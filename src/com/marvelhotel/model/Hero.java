package com.marvelhotel.model;

/**
 * The Marvel hero each room is themed after. The key matches the hero keys
 * used by the Marvel Hotel web site (assets named iron.jpg, captain.jpg, ...).
 */
public enum Hero {
    IRON_MAN("iron", "Iron Man", "\u001B[38;5;214m"),
    CAPTAIN_AMERICA("captain", "Captain America", "\u001B[34m"),
    THOR("thor", "Thor", "\u001B[35m"),
    HULK("hulk", "Hulk", "\u001B[32m"),
    BLACK_WIDOW("widow", "Black Widow", "\u001B[31m"),
    BLACK_PANTHER("panther", "Black Panther", "\u001B[38;5;99m"),
    SPIDER_MAN("spider", "Spider-Man", "\u001B[38;5;196m");

    public static final String RESET = "\u001B[0m";

    private final String key;
    private final String displayName;
    private final String ansiColor;

    Hero(String key, String displayName, String ansiColor) {
        this.key = key;
        this.displayName = displayName;
        this.ansiColor = ansiColor;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    /** ANSI color used to tint this hero's room in the console. */
    public String ansiColor() {
        return ansiColor;
    }

    public static Hero fromKey(String key) {
        for (Hero h : values()) {
            if (h.key.equalsIgnoreCase(key.trim())) {
                return h;
            }
        }
        throw new IllegalArgumentException("Unknown hero key: " + key);
    }
}

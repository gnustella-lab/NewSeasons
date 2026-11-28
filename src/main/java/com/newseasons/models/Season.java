/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.models;

public enum Season {
    SPRING("Spring", "\u00a7a"),
    SUMMER("Summer", "\u00a7e"),
    FALL("Fall", "\u00a76"),
    WINTER("Winter", "\u00a7b");

    private final String displayName;
    private final String color;

    private Season(String displayName, String color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getColor() {
        return this.color;
    }

    public Season next() {
        return Season.values()[(this.ordinal() + 1) % Season.values().length];
    }

    public static Season fromString(String value) {
        for (Season season : Season.values()) {
            if (!season.name().equalsIgnoreCase(value)) continue;
            return season;
        }
        return null;
    }
}


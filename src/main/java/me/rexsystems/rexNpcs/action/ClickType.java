package me.rexsystems.rexNpcs.action;

import java.util.Locale;

public enum ClickType {
    LEFT,
    RIGHT,
    ANY;

    public boolean matches(ClickType actual) {
        return this == ANY || actual == ANY || this == actual;
    }

    public static ClickType parse(String input) {
        if (input == null) {
            return null;
        }
        return switch (input.trim().toLowerCase(Locale.ROOT)) {
            case "left", "left-click", "l" -> LEFT;
            case "right", "right-click", "r" -> RIGHT;
            case "any", "both", "all" -> ANY;
            default -> null;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}

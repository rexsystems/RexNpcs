package me.rexsystems.rexNpcs.skin;

import java.util.Locale;

public enum SkinType {
    NONE,
    PLAYER,
    URL,
    TEXTURE;

    public static SkinType parse(String input, SkinType fallback) {
        if (input == null) {
            return fallback;
        }
        try {
            return valueOf(input.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}

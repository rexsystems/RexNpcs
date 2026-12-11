package me.rexsystems.rexNpcs.npc;

import java.util.Locale;
import java.util.regex.Pattern;

public final class NpcIds {

    private static final Pattern VALID = Pattern.compile("^[a-z0-9_-]{1,32}$");

    private NpcIds() {
    }

    public static String normalize(String input) {
        return input == null ? "" : input.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String id) {
        return id != null && VALID.matcher(id).matches();
    }
}

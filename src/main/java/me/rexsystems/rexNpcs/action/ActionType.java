package me.rexsystems.rexNpcs.action;

import java.util.Locale;

public enum ActionType {
    PLAYER("player"),
    CONSOLE("console"),
    MESSAGE("message"),
    ACTIONBAR("actionbar"),
    SERVER("server"),
    SOUND("sound");

    private final String id;

    ActionType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static ActionType parse(String input) {
        if (input == null) {
            return null;
        }
        String key = input.trim().toLowerCase(Locale.ROOT);
        if (key.startsWith("[") && key.endsWith("]")) {
            key = key.substring(1, key.length() - 1).trim();
        }
        return switch (key) {
            case "player", "cmd", "command" -> PLAYER;
            case "console" -> CONSOLE;
            case "message", "msg", "chat" -> MESSAGE;
            case "actionbar", "action-bar" -> ACTIONBAR;
            case "server", "connect" -> SERVER;
            case "sound" -> SOUND;
            default -> null;
        };
    }
}

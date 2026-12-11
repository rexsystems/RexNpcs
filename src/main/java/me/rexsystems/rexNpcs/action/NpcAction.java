package me.rexsystems.rexNpcs.action;

import java.util.Locale;

/**
 * One thing an NPC does when clicked. Stored in npcs.yml as {@code "right: [console] say hi {player}"}.
 * The click part is optional and means "any" when left out.
 */
public record NpcAction(ClickType click, ActionType type, String value) {

    public NpcAction {
        click = click == null ? ClickType.ANY : click;
        value = value == null ? "" : value.trim();
    }

    public static NpcAction parse(String line) {
        if (line == null) {
            return null;
        }
        String rest = line.trim();
        if (rest.isEmpty()) {
            return null;
        }
        ClickType click = ClickType.ANY;
        int colon = rest.indexOf(':');
        int bracket = rest.indexOf('[');
        if (colon > 0 && (bracket < 0 || colon < bracket)) {
            ClickType parsed = ClickType.parse(rest.substring(0, colon));
            if (parsed != null) {
                click = parsed;
                rest = rest.substring(colon + 1).trim();
            }
        }
        if (!rest.startsWith("[")) {
            return null;
        }
        int close = rest.indexOf(']');
        if (close < 0) {
            return null;
        }
        ActionType type = ActionType.parse(rest.substring(0, close + 1));
        if (type == null) {
            return null;
        }
        String value = rest.substring(close + 1).trim();
        if (value.startsWith("/") && (type == ActionType.PLAYER || type == ActionType.CONSOLE)) {
            value = value.substring(1);
        }
        if (value.isEmpty()) {
            return null;
        }
        return new NpcAction(click, type, value);
    }

    public String serialize() {
        return click.id() + ": [" + type.id() + "] " + value;
    }

    public String display() {
        return click.name().toLowerCase(Locale.ROOT) + " [" + type.id() + "] " + value;
    }
}

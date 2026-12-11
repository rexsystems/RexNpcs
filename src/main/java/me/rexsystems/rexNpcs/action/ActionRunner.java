package me.rexsystems.rexNpcs.action;

import me.rexsystems.rexNpcs.RexNpcs;
import me.rexsystems.rexNpcs.npc.NpcDefinition;
import me.rexsystems.rexNpcs.util.MessageService;
import me.rexsystems.rexNpcs.util.Placeholders;
import me.rexsystems.rexNpcs.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ActionRunner {

    public static final String PROXY_CHANNEL = "BungeeCord";

    private ActionRunner() {
    }

    /** Runs on the clicking player's thread. */
    public static void run(RexNpcs plugin, Player player, NpcDefinition npc, List<NpcAction> actions) {
        Map<String, String> values = Map.of(
                "player", player.getName(),
                "uuid", player.getUniqueId().toString(),
                "world", player.getWorld().getName(),
                "npc", npc.id());
        for (NpcAction action : actions) {
            try {
                runOne(plugin, player, action, values);
            } catch (RuntimeException failure) {
                plugin.getLogger().warning("NPC " + npc.id() + " action '" + action.serialize() + "' failed: " + failure.getMessage());
            }
        }
    }

    private static void runOne(RexNpcs plugin, Player player, NpcAction action, Map<String, String> values) {
        switch (action.type()) {
            case PLAYER -> player.performCommand(command(player, action.value(), values));
            case CONSOLE -> {
                String command = command(player, action.value(), values);
                SchedulerUtils.runSync(plugin, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
            }
            case MESSAGE -> MessageService.send(player, Placeholders.apply(player, action.value()), values);
            case ACTIONBAR -> MessageService.actionBar(player, Placeholders.apply(player, action.value()), values);
            case SERVER -> connect(plugin, player, command(player, action.value(), values));
            case SOUND -> sound(player, action.value());
        }
    }

    /** Fills placeholders without MiniMessage escaping, since the text is a command. */
    public static String fill(String text, Map<String, String> values) {
        String result = text;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    private static String command(Player player, String text, Map<String, String> values) {
        String filled = fill(text, values);
        return Placeholders.apply(player, filled);
    }

    private static void connect(RexNpcs plugin, Player player, String server) {
        if (!plugin.settings().proxyEnabled() || server.isBlank()) {
            return;
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF("Connect");
            out.writeUTF(server.trim());
            player.sendPluginMessage(plugin, PROXY_CHANNEL, bytes.toByteArray());
        } catch (IOException failure) {
            plugin.getLogger().warning("Could not send " + player.getName() + " to " + server + ": " + failure.getMessage());
        }
    }

    private static void sound(Player player, String value) {
        String[] parts = value.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return;
        }
        float volume = parts.length > 1 ? parseFloat(parts[1], 1F) : 1F;
        float pitch = parts.length > 2 ? parseFloat(parts[2], 1F) : 1F;
        Sound sound = soundConstant(parts[0]);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        } else {
            player.playSound(player.getLocation(), parts[0].toLowerCase(Locale.ROOT), volume, pitch);
        }
    }

    private static Sound soundConstant(String name) {
        try {
            Field field = Sound.class.getField(name.toUpperCase(Locale.ROOT));
            Object value = field.get(null);
            return value instanceof Sound sound ? sound : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static float parseFloat(String input, float fallback) {
        try {
            return Float.parseFloat(input);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}

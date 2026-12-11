package me.rexsystems.rexNpcs.command;

import me.rexsystems.rexNpcs.RexNpcs;
import me.rexsystems.rexNpcs.action.ActionType;
import me.rexsystems.rexNpcs.action.ClickType;
import me.rexsystems.rexNpcs.action.NpcAction;
import me.rexsystems.rexNpcs.config.Settings;
import me.rexsystems.rexNpcs.npc.NpcDefinition;
import me.rexsystems.rexNpcs.npc.NpcIds;
import me.rexsystems.rexNpcs.npc.NpcManager;
import me.rexsystems.rexNpcs.npc.NpcStore;
import me.rexsystems.rexNpcs.skin.SkinProfiles;
import me.rexsystems.rexNpcs.skin.SkinSpec;
import me.rexsystems.rexNpcs.skin.SkinTextures;
import me.rexsystems.rexNpcs.skin.SkinType;
import me.rexsystems.rexNpcs.util.MessageService;
import me.rexsystems.rexNpcs.util.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class NpcCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "help", "create", "remove", "list", "info", "tp", "movehere", "name", "description", "skin",
            "look", "glow", "pose", "equip", "hologram", "action", "permission", "cooldown", "reload");
    private static final List<String> SLOTS = List.of("hand", "offhand", "head", "chest", "legs", "feet");
    private static final List<String> ON_OFF = List.of("on", "off");

    private final RexNpcs plugin;

    public NpcCommand(RexNpcs plugin) {
        this.plugin = plugin;
    }

    private NpcManager npcs() {
        return plugin.npcs();
    }

    private Settings settings() {
        return plugin.settings();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("reload")) {
            if (!sender.hasPermission("rexnpcs.reload") && !sender.hasPermission("rexnpcs.admin")) {
                return send(sender, "no-permission");
            }
            int count = plugin.reloadPlugin();
            return send(sender, "reload", Map.of("count", Integer.toString(count)));
        }
        if (!sender.hasPermission("rexnpcs.admin")) {
            return send(sender, "no-permission");
        }
        switch (sub) {
            case "create" -> create(sender, args);
            case "remove", "delete" -> remove(sender, args);
            case "list" -> list(sender);
            case "info" -> withNpc(sender, args, 2, "/npc info <id>", npc -> info(sender, npc));
            case "tp", "teleport" -> withNpc(sender, args, 2, "/npc tp <id>", npc -> teleport(sender, npc));
            case "movehere" -> withNpc(sender, args, 2, "/npc movehere <id>", npc -> moveHere(sender, npc));
            case "name" -> withNpc(sender, args, 3, "/npc name <id> <text|none>", npc -> {
                npc.setName(textOrNone(args, 2));
                updated(sender, npc);
            });
            case "description", "desc" -> withNpc(sender, args, 3, "/npc description <id> <text|none>", npc -> {
                npc.setDescription(textOrNone(args, 2));
                updated(sender, npc);
            });
            case "skin" -> withNpc(sender, args, 3, "/npc skin <id> <player [lock]|url <url> [slim]|texture <value> [signature]|none>",
                    npc -> skin(sender, npc, args));
            case "look" -> withNpc(sender, args, 3, "/npc look <id> <on|off>", npc -> {
                npc.setLookAtPlayers(isOn(args[2]));
                updated(sender, npc);
            });
            case "glow" -> withNpc(sender, args, 3, "/npc glow <id> <on|off>", npc -> {
                npc.setGlowing(isOn(args[2]));
                updated(sender, npc);
            });
            case "pose" -> withNpc(sender, args, 3, "/npc pose <id> <pose>", npc -> pose(sender, npc, args[2]));
            case "equip" -> withNpc(sender, args, 3, "/npc equip <id> <slot> [clear]", npc -> equip(sender, npc, args));
            case "hologram", "holo" -> withNpc(sender, args, 3, "/npc hologram <id> <add|set|remove|clear> ...", npc -> hologram(sender, npc, args));
            case "action", "actions" -> withNpc(sender, args, 3, "/npc action <id> <add|list|remove|clear> ...", npc -> action(sender, npc, args));
            case "permission", "perm" -> withNpc(sender, args, 3, "/npc permission <id> <node|none>", npc -> {
                npc.setPermission(args[2].equalsIgnoreCase("none") ? null : args[2]);
                saved(sender, npc);
            });
            case "cooldown" -> withNpc(sender, args, 3, "/npc cooldown <id> <seconds>", npc -> {
                Double seconds = number(sender, args[2]);
                if (seconds != null) {
                    npc.setCooldownSeconds(seconds);
                    saved(sender, npc);
                }
            });
            default -> help(sender);
        }
        return true;
    }

    // ---------------------------------------------------------------- subcommands

    private void help(CommandSender sender) {
        send(sender, "help-header");
        for (String line : settings().helpLines()) {
            MessageService.send(sender, line);
        }
    }

    private void create(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only");
            return;
        }
        if (args.length < 2) {
            usage(sender, "/npc create <id> [skin]");
            return;
        }
        String id = NpcIds.normalize(args[1]);
        if (!NpcIds.isValid(id)) {
            send(sender, "invalid-id");
            return;
        }
        if (npcs().get(id) != null) {
            send(sender, "already-exists", Map.of("id", id));
            return;
        }
        NpcDefinition npc = new NpcDefinition(id);
        npc.setLocation(player.getLocation());
        npc.setName("<white>" + args[1]);
        String skinName = args.length >= 3 ? args[2] : player.getName();
        if (SkinTextures.isValidPlayerName(skinName)) {
            npc.setSkin(SkinSpec.player(skinName));
        }
        npcs().add(npc);
        send(sender, "created", Map.of("id", id));
    }

    private void remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            usage(sender, "/npc remove <id>");
            return;
        }
        String id = NpcIds.normalize(args[1]);
        if (!npcs().remove(id)) {
            send(sender, "unknown-npc", Map.of("id", id));
            return;
        }
        send(sender, "removed", Map.of("id", id));
    }

    private void list(CommandSender sender) {
        List<NpcDefinition> all = new ArrayList<>(npcs().all());
        if (all.isEmpty()) {
            send(sender, "list-empty");
            return;
        }
        send(sender, "list-header", Map.of("count", Integer.toString(all.size())));
        for (NpcDefinition npc : all) {
            MessageService.send(sender, settings().message("list-entry"), locationValues(npc));
        }
    }

    private void info(CommandSender sender, NpcDefinition npc) {
        Map<String, String> values = locationValues(npc);
        values.put("name", npc.name() == null ? "none" : npc.name());
        values.put("description", npc.description() == null ? "none" : npc.description());
        values.put("skin", npc.skin().describe());
        values.put("pose", npc.pose().name().toLowerCase(Locale.ROOT));
        values.put("look", npc.lookAtPlayers() ? "yes" : "no");
        values.put("glow", npc.glowing() ? "yes" : "no");
        values.put("permission", npc.permission() == null ? "none" : npc.permission());
        values.put("cooldown", trim(npc.cooldownSeconds()));
        values.put("lines", Integer.toString(npc.hologram().size()));
        values.put("actions", Integer.toString(npc.actions().size()));
        for (String line : settings().infoLines()) {
            MessageService.send(sender, line, values);
        }
    }

    private void teleport(CommandSender sender, NpcDefinition npc) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only");
            return;
        }
        Location location = npc.location();
        if (location == null) {
            send(sender, "world-missing", Map.of("id", npc.id()));
            return;
        }
        player.teleportAsync(location);
        send(sender, "teleported", Map.of("id", npc.id()));
    }

    private void moveHere(CommandSender sender, NpcDefinition npc) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only");
            return;
        }
        npc.setLocation(player.getLocation());
        npcs().changed(npc);
        send(sender, "moved", Map.of("id", npc.id()));
    }

    private void skin(CommandSender sender, NpcDefinition npc, String[] args) {
        String mode = args[2].toLowerCase(Locale.ROOT);
        switch (mode) {
            case "none", "default", "reset" -> setSkin(sender, npc, SkinSpec.NONE);
            case "url" -> {
                if (args.length < 4) {
                    usage(sender, "/npc skin <id> url <url> [slim]");
                    return;
                }
                String url = SkinTextures.normalizeUrl(args[3]);
                if (url == null) {
                    send(sender, "skin-bad-url");
                    return;
                }
                boolean slim = args.length >= 5 && args[4].equalsIgnoreCase("slim");
                setSkin(sender, npc, new SkinSpec(SkinType.URL, url, null, slim));
            }
            case "texture" -> {
                if (args.length < 4) {
                    usage(sender, "/npc skin <id> texture <value> [signature]");
                    return;
                }
                if (!SkinTextures.isBase64(args[3])) {
                    send(sender, "skin-bad-texture");
                    return;
                }
                String signature = args.length >= 5 ? args[4] : null;
                setSkin(sender, npc, new SkinSpec(SkinType.TEXTURE, args[3], signature, false));
            }
            default -> {
                String name = args[2];
                if (!SkinTextures.isValidPlayerName(name)) {
                    send(sender, "skin-bad-name");
                    return;
                }
                boolean lock = args.length >= 4 && args[3].equalsIgnoreCase("lock");
                if (!lock) {
                    setSkin(sender, npc, SkinSpec.player(name));
                    return;
                }
                send(sender, "skin-resolving", Map.of("player", name));
                SkinProfiles.lock(name).whenComplete((skin, failure) -> later(sender, () -> {
                    if (failure != null || skin == null) {
                        send(sender, "skin-not-found", Map.of("player", name));
                        return;
                    }
                    setSkin(sender, npc, skin);
                }));
            }
        }
    }

    private void setSkin(CommandSender sender, NpcDefinition npc, SkinSpec skin) {
        npc.setSkin(skin);
        npcs().changed(npc);
        send(sender, "skin-set", Map.of("id", npc.id(), "skin", skin.describe()));
    }

    private void pose(CommandSender sender, NpcDefinition npc, String input) {
        Pose pose;
        try {
            pose = Pose.valueOf(input.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            pose = null;
        }
        if (pose == null || !(pose == Pose.STANDING || Mannequin.validPoses().contains(pose))) {
            send(sender, "bad-pose", Map.of("poses", String.join(", ", poseNames())));
            return;
        }
        npc.setPose(pose);
        updated(sender, npc);
    }

    private void equip(CommandSender sender, NpcDefinition npc, String[] args) {
        EquipmentSlot slot = NpcStore.parseSlot(args[2]);
        if (slot == null) {
            send(sender, "bad-slot");
            return;
        }
        if (args.length >= 4 && args[3].equalsIgnoreCase("clear")) {
            npc.setEquipment(slot, null);
            updated(sender, npc);
            return;
        }
        if (!(sender instanceof Player player)) {
            send(sender, "players-only");
            return;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            send(sender, "equip-empty");
            return;
        }
        npc.setEquipment(slot, hand);
        updated(sender, npc);
    }

    private void hologram(CommandSender sender, NpcDefinition npc, String[] args) {
        List<String> lines = npc.hologram();
        String mode = args[2].toLowerCase(Locale.ROOT);
        switch (mode) {
            case "add" -> {
                if (args.length < 4) {
                    usage(sender, "/npc hologram <id> add <text>");
                    return;
                }
                lines.add(join(args, 3));
            }
            case "set" -> {
                if (args.length < 5) {
                    usage(sender, "/npc hologram <id> set <line> <text>");
                    return;
                }
                Integer index = lineIndex(sender, args[3], lines.size());
                if (index == null) {
                    return;
                }
                lines.set(index, join(args, 4));
            }
            case "remove" -> {
                if (args.length < 4) {
                    usage(sender, "/npc hologram <id> remove <line>");
                    return;
                }
                Integer index = lineIndex(sender, args[3], lines.size());
                if (index == null) {
                    return;
                }
                lines.remove((int) index);
            }
            case "clear" -> lines.clear();
            default -> {
                usage(sender, "/npc hologram <id> <add|set|remove|clear> ...");
                return;
            }
        }
        npc.setHologram(lines);
        updated(sender, npc);
    }

    private void action(CommandSender sender, NpcDefinition npc, String[] args) {
        List<NpcAction> actions = npc.actions();
        String mode = args[2].toLowerCase(Locale.ROOT);
        switch (mode) {
            case "add" -> {
                ClickType click = args.length >= 4 ? ClickType.parse(args[3]) : null;
                ActionType type = args.length >= 5 ? ActionType.parse(args[4]) : null;
                if (click == null || type == null || args.length < 6) {
                    send(sender, "bad-action");
                    return;
                }
                NpcAction action = NpcAction.parse(click.id() + ": [" + type.id() + "] " + join(args, 5));
                if (action == null) {
                    send(sender, "bad-action");
                    return;
                }
                actions.add(action);
                npc.setActions(actions);
                npcs().saveAsync();
                send(sender, "action-added", Map.of("id", npc.id(), "number", Integer.toString(actions.size())));
            }
            case "list" -> {
                if (actions.isEmpty()) {
                    send(sender, "action-list-empty", Map.of("id", npc.id()));
                    return;
                }
                send(sender, "action-list-header", Map.of("id", npc.id()));
                for (int i = 0; i < actions.size(); i++) {
                    MessageService.send(sender, settings().message("action-list-entry"),
                            Map.of("number", Integer.toString(i + 1), "action", actions.get(i).display()));
                }
            }
            case "remove" -> {
                if (args.length < 4) {
                    usage(sender, "/npc action <id> remove <number>");
                    return;
                }
                Integer index = lineIndex(sender, args[3], actions.size());
                if (index == null) {
                    return;
                }
                actions.remove((int) index);
                npc.setActions(actions);
                saved(sender, npc);
            }
            case "clear" -> {
                npc.setActions(List.of());
                saved(sender, npc);
            }
            default -> usage(sender, "/npc action <id> <add|list|remove|clear> ...");
        }
    }

    // ---------------------------------------------------------------- helpers

    private interface NpcTask {
        void run(NpcDefinition npc);
    }

    private void withNpc(CommandSender sender, String[] args, int minArgs, String usage, NpcTask task) {
        if (args.length < minArgs) {
            usage(sender, usage);
            return;
        }
        NpcDefinition npc = npcs().get(args[1]);
        if (npc == null) {
            send(sender, "unknown-npc", Map.of("id", NpcIds.normalize(args[1])));
            return;
        }
        task.run(npc);
    }

    /** Respawns the NPC so a visible change shows at once. */
    private void updated(CommandSender sender, NpcDefinition npc) {
        npcs().changed(npc);
        send(sender, "updated", Map.of("id", npc.id()));
    }

    /** Saves a change that doesn't affect how the NPC looks. */
    private void saved(CommandSender sender, NpcDefinition npc) {
        npcs().saveAsync();
        send(sender, "updated", Map.of("id", npc.id()));
    }

    private void later(CommandSender sender, Runnable task) {
        if (sender instanceof Player player) {
            SchedulerUtils.runForPlayer(plugin, player, task);
        } else {
            SchedulerUtils.runSync(plugin, task);
        }
    }

    private Integer lineIndex(CommandSender sender, String input, int size) {
        try {
            int number = Integer.parseInt(input);
            if (number >= 1 && number <= size) {
                return number - 1;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the message
        }
        send(sender, "bad-line", Map.of("value", input));
        return null;
    }

    private Double number(CommandSender sender, String input) {
        try {
            double value = Double.parseDouble(input);
            if (value >= 0 && Double.isFinite(value)) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // falls through to the message
        }
        send(sender, "bad-number", Map.of("value", input));
        return null;
    }

    private static String textOrNone(String[] args, int from) {
        String text = join(args, from);
        return text.equalsIgnoreCase("none") ? null : text;
    }

    private static String join(String[] args, int from) {
        if (from >= args.length) {
            return "";
        }
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    private static boolean isOn(String input) {
        String value = input.toLowerCase(Locale.ROOT);
        return value.equals("on") || value.equals("true") || value.equals("yes");
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private static Map<String, String> locationValues(NpcDefinition npc) {
        Map<String, String> values = new HashMap<>();
        values.put("id", npc.id());
        values.put("world", String.valueOf(npc.worldName()));
        values.put("x", Long.toString(Math.round(npc.x())));
        values.put("y", Long.toString(Math.round(npc.y())));
        values.put("z", Long.toString(Math.round(npc.z())));
        return values;
    }

    private static List<String> poseNames() {
        List<String> names = new ArrayList<>();
        names.add("standing");
        for (Pose pose : Mannequin.validPoses()) {
            String name = pose.name().toLowerCase(Locale.ROOT);
            if (!names.contains(name)) {
                names.add(name);
            }
        }
        return names;
    }

    private void usage(CommandSender sender, String usage) {
        send(sender, "usage", Map.of("usage", usage));
    }

    private boolean send(CommandSender sender, String key) {
        MessageService.send(sender, settings().prefixed(key));
        return true;
    }

    private boolean send(CommandSender sender, String key, Map<String, String> values) {
        MessageService.send(sender, settings().prefixed(key), values);
        return true;
    }

    // ---------------------------------------------------------------- tab completion

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("rexnpcs.admin")) {
            return args.length == 1 && sender.hasPermission("rexnpcs.reload") ? filter(List.of("reload"), args[0]) : List.of();
        }
        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("create") || sub.equals("help") || sub.equals("list") || sub.equals("reload")) {
                return List.of();
            }
            return filter(npcs().ids(), args[1]);
        }
        String third = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "";
        return switch (sub) {
            case "create" -> args.length == 3 ? filter(onlineNames(), args[2]) : List.of();
            case "skin" -> skinCompletions(args);
            case "look", "glow" -> args.length == 3 ? filter(ON_OFF, args[2]) : List.of();
            case "pose" -> args.length == 3 ? filter(poseNames(), args[2]) : List.of();
            case "equip" -> args.length == 3 ? filter(SLOTS, args[2]) : args.length == 4 ? filter(List.of("clear"), args[3]) : List.of();
            case "name", "description", "desc" -> args.length == 3 ? filter(List.of("none"), args[2]) : List.of();
            case "permission", "perm" -> args.length == 3 ? filter(List.of("none", "rexnpcs.npc." + NpcIds.normalize(args[1])), args[2]) : List.of();
            case "cooldown" -> args.length == 3 ? filter(List.of("0", "5", "30", "60"), args[2]) : List.of();
            case "hologram", "holo" -> {
                if (args.length == 3) {
                    yield filter(List.of("add", "set", "remove", "clear"), args[2]);
                }
                if (args.length == 4 && (third.equals("set") || third.equals("remove"))) {
                    yield filter(numbers(lineCount(args[1], true)), args[3]);
                }
                yield List.of();
            }
            case "action", "actions" -> {
                if (args.length == 3) {
                    yield filter(List.of("add", "list", "remove", "clear"), args[2]);
                }
                if (third.equals("add") && args.length == 4) {
                    yield filter(List.of("right", "left", "any"), args[3]);
                }
                if (third.equals("add") && args.length == 5) {
                    yield filter(Arrays.stream(ActionType.values()).map(ActionType::id).toList(), args[4]);
                }
                if (third.equals("remove") && args.length == 4) {
                    yield filter(numbers(lineCount(args[1], false)), args[3]);
                }
                yield List.of();
            }
            default -> List.of();
        };
    }

    private List<String> skinCompletions(String[] args) {
        if (args.length == 3) {
            List<String> options = new ArrayList<>(List.of("url", "texture", "none"));
            options.addAll(onlineNames());
            return filter(options, args[2]);
        }
        String mode = args[2].toLowerCase(Locale.ROOT);
        if (args.length == 4 && !mode.equals("url") && !mode.equals("texture") && !mode.equals("none")) {
            return filter(List.of("lock"), args[3]);
        }
        if (args.length == 5 && mode.equals("url")) {
            return filter(List.of("slim"), args[4]);
        }
        return List.of();
    }

    private int lineCount(String id, boolean hologram) {
        NpcDefinition npc = npcs().get(id);
        if (npc == null) {
            return 0;
        }
        return hologram ? npc.hologram().size() : npc.actions().size();
    }

    private static List<String> numbers(int count) {
        List<String> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(Integer.toString(i));
        }
        return result;
    }

    private List<String> onlineNames() {
        return plugin.getServer().getOnlinePlayers().stream().map(Player::getName).toList();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}

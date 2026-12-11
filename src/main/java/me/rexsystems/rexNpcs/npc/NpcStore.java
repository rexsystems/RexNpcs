package me.rexsystems.rexNpcs.npc;

import me.rexsystems.rexNpcs.action.NpcAction;
import me.rexsystems.rexNpcs.skin.SkinSpec;
import me.rexsystems.rexNpcs.skin.SkinType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Reads and writes plugins/RexNpcs/npcs.yml. */
public final class NpcStore {

    private final Plugin plugin;
    private final File file;
    private final Object lock = new Object();

    public NpcStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "npcs.yml");
    }

    public Map<String, NpcDefinition> load() {
        Map<String, NpcDefinition> result = new LinkedHashMap<>();
        synchronized (lock) {
            if (!file.exists()) {
                return result;
            }
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection root = yaml.getConfigurationSection("npcs");
            if (root == null) {
                return result;
            }
            for (String key : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(key);
                String id = NpcIds.normalize(key);
                if (section == null || !NpcIds.isValid(id)) {
                    plugin.getLogger().warning("Skipping NPC with invalid id: " + key);
                    continue;
                }
                try {
                    result.put(id, read(id, section));
                } catch (RuntimeException failure) {
                    plugin.getLogger().warning("Could not load NPC " + key + ": " + failure.getMessage());
                }
            }
        }
        return result;
    }

    private NpcDefinition read(String id, ConfigurationSection section) {
        NpcDefinition npc = new NpcDefinition(id);
        npc.setLocation(
                section.getString("location.world", "world"),
                section.getDouble("location.x"),
                section.getDouble("location.y"),
                section.getDouble("location.z"),
                (float) section.getDouble("location.yaw"),
                (float) section.getDouble("location.pitch"));
        npc.setName(section.getString("name"));
        npc.setDescription(section.getString("description"));
        npc.setSkin(new SkinSpec(
                SkinType.parse(section.getString("skin.type"), SkinType.NONE),
                section.getString("skin.value", ""),
                section.getString("skin.signature"),
                section.getBoolean("skin.slim", false)));
        npc.setLookAtPlayers(section.getBoolean("look-at-players", true));
        npc.setGlowing(section.getBoolean("glowing", false));
        npc.setPose(parsePose(section.getString("pose", "STANDING")));
        npc.setPermission(section.getString("permission"));
        npc.setCooldownSeconds(section.getDouble("cooldown-seconds", 0D));
        npc.setHologram(section.getStringList("hologram"));

        List<NpcAction> actions = new ArrayList<>();
        for (String line : section.getStringList("actions")) {
            NpcAction action = NpcAction.parse(line);
            if (action == null) {
                plugin.getLogger().warning("NPC " + id + ": ignoring action line '" + line + "'");
                continue;
            }
            actions.add(action);
        }
        npc.setActions(actions);

        ConfigurationSection equipment = section.getConfigurationSection("equipment");
        if (equipment != null) {
            for (String slotKey : equipment.getKeys(false)) {
                EquipmentSlot slot = parseSlot(slotKey);
                ItemStack item = equipment.getItemStack(slotKey);
                if (slot != null && item != null) {
                    npc.setEquipment(slot, item);
                }
            }
        }
        return npc;
    }

    public void save(Collection<NpcDefinition> npcs) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "RexNpcs data. Edit with /npc while the server runs, or edit here and run /npc reload.",
                "Action lines: '<left|right|any>: [player|console|message|actionbar|server|sound] <value>'"));
        for (NpcDefinition npc : npcs) {
            String base = "npcs." + npc.id() + ".";
            yaml.set(base + "location.world", npc.worldName());
            yaml.set(base + "location.x", round(npc.x()));
            yaml.set(base + "location.y", round(npc.y()));
            yaml.set(base + "location.z", round(npc.z()));
            yaml.set(base + "location.yaw", round(npc.yaw()));
            yaml.set(base + "location.pitch", round(npc.pitch()));
            yaml.set(base + "name", npc.name());
            yaml.set(base + "description", npc.description());
            SkinSpec skin = npc.skin();
            yaml.set(base + "skin.type", skin.type().name());
            yaml.set(base + "skin.value", skin.value());
            yaml.set(base + "skin.signature", skin.signature());
            yaml.set(base + "skin.slim", skin.slim());
            yaml.set(base + "look-at-players", npc.lookAtPlayers());
            yaml.set(base + "glowing", npc.glowing());
            yaml.set(base + "pose", npc.pose().name());
            yaml.set(base + "permission", npc.permission());
            yaml.set(base + "cooldown-seconds", npc.cooldownSeconds());
            yaml.set(base + "hologram", npc.hologram());
            List<String> actions = new ArrayList<>();
            for (NpcAction action : npc.actions()) {
                actions.add(action.serialize());
            }
            yaml.set(base + "actions", actions);
            for (Map.Entry<EquipmentSlot, ItemStack> entry : npc.equipment().entrySet()) {
                yaml.set(base + "equipment." + entry.getKey().name().toLowerCase(Locale.ROOT), entry.getValue());
            }
        }
        synchronized (lock) {
            try {
                plugin.getDataFolder().mkdirs();
                File temp = new File(plugin.getDataFolder(), "npcs.yml.tmp");
                yaml.save(temp);
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException failure) {
                plugin.getLogger().severe("Could not save npcs.yml: " + failure.getMessage());
            }
        }
    }

    private static double round(double value) {
        return Math.round(value * 1000D) / 1000D;
    }

    public static Pose parsePose(String input) {
        if (input == null) {
            return Pose.STANDING;
        }
        try {
            return Pose.valueOf(input.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return Pose.STANDING;
        }
    }

    public static EquipmentSlot parseSlot(String input) {
        if (input == null) {
            return null;
        }
        return switch (input.trim().toLowerCase(Locale.ROOT)) {
            case "hand", "mainhand", "main_hand" -> EquipmentSlot.HAND;
            case "offhand", "off_hand" -> EquipmentSlot.OFF_HAND;
            case "head", "helmet" -> EquipmentSlot.HEAD;
            case "chest", "chestplate" -> EquipmentSlot.CHEST;
            case "legs", "leggings" -> EquipmentSlot.LEGS;
            case "feet", "boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    public static String slotName(EquipmentSlot slot) {
        return switch (slot) {
            case HAND -> "hand";
            case OFF_HAND -> "offhand";
            case HEAD -> "head";
            case CHEST -> "chest";
            case LEGS -> "legs";
            case FEET -> "feet";
            default -> slot.name().toLowerCase(Locale.ROOT);
        };
    }
}

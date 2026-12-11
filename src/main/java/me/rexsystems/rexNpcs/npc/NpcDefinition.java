package me.rexsystems.rexNpcs.npc;

import me.rexsystems.rexNpcs.action.NpcAction;
import me.rexsystems.rexNpcs.skin.SkinSpec;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Saved state of one NPC. Only touched from command and load code; spawned entities read a snapshot.
 */
public final class NpcDefinition {

    private final String id;
    private String world;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private String name;
    private String description;
    private SkinSpec skin = SkinSpec.NONE;
    private boolean lookAtPlayers = true;
    private boolean glowing;
    private Pose pose = Pose.STANDING;
    private String permission;
    private double cooldownSeconds;
    private final List<String> hologram = new ArrayList<>();
    private final List<NpcAction> actions = new ArrayList<>();
    private final Map<EquipmentSlot, ItemStack> equipment = new EnumMap<>(EquipmentSlot.class);

    public NpcDefinition(String id) {
        this.id = id;
    }

    public synchronized NpcDefinition copy() {
        NpcDefinition copy = new NpcDefinition(id);
        copy.world = world;
        copy.x = x;
        copy.y = y;
        copy.z = z;
        copy.yaw = yaw;
        copy.pitch = pitch;
        copy.name = name;
        copy.description = description;
        copy.skin = skin;
        copy.lookAtPlayers = lookAtPlayers;
        copy.glowing = glowing;
        copy.pose = pose;
        copy.permission = permission;
        copy.cooldownSeconds = cooldownSeconds;
        copy.hologram.addAll(hologram);
        copy.actions.addAll(actions);
        for (Map.Entry<EquipmentSlot, ItemStack> entry : equipment.entrySet()) {
            copy.equipment.put(entry.getKey(), entry.getValue().clone());
        }
        return copy;
    }

    public String id() {
        return id;
    }

    public synchronized void setLocation(Location location) {
        this.world = location.getWorld() == null ? world : location.getWorld().getName();
        this.x = location.getX();
        this.y = location.getY();
        this.z = location.getZ();
        this.yaw = location.getYaw();
        this.pitch = location.getPitch();
    }

    public synchronized void setLocation(String world, double x, double y, double z, float yaw, float pitch) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    /** @return the location, or null when the world is not loaded */
    public synchronized Location location() {
        World loaded = world == null ? null : Bukkit.getWorld(world);
        if (loaded == null) {
            return null;
        }
        return new Location(loaded, x, y, z, yaw, pitch);
    }

    public synchronized String worldName() {
        return world;
    }

    public synchronized double x() {
        return x;
    }

    public synchronized double y() {
        return y;
    }

    public synchronized double z() {
        return z;
    }

    public synchronized float yaw() {
        return yaw;
    }

    public synchronized float pitch() {
        return pitch;
    }

    public synchronized int chunkX() {
        return (int) Math.floor(x) >> 4;
    }

    public synchronized int chunkZ() {
        return (int) Math.floor(z) >> 4;
    }

    public synchronized String name() {
        return name;
    }

    public synchronized void setName(String name) {
        this.name = name == null || name.isBlank() ? null : name;
    }

    public synchronized String description() {
        return description;
    }

    public synchronized void setDescription(String description) {
        this.description = description == null || description.isBlank() ? null : description;
    }

    public synchronized SkinSpec skin() {
        return skin;
    }

    public synchronized void setSkin(SkinSpec skin) {
        this.skin = skin == null ? SkinSpec.NONE : skin;
    }

    public synchronized boolean lookAtPlayers() {
        return lookAtPlayers;
    }

    public synchronized void setLookAtPlayers(boolean lookAtPlayers) {
        this.lookAtPlayers = lookAtPlayers;
    }

    public synchronized boolean glowing() {
        return glowing;
    }

    public synchronized void setGlowing(boolean glowing) {
        this.glowing = glowing;
    }

    public synchronized Pose pose() {
        return pose;
    }

    public synchronized void setPose(Pose pose) {
        this.pose = pose == null ? Pose.STANDING : pose;
    }

    public synchronized String permission() {
        return permission;
    }

    public synchronized void setPermission(String permission) {
        this.permission = permission == null || permission.isBlank() ? null : permission.trim();
    }

    public synchronized double cooldownSeconds() {
        return cooldownSeconds;
    }

    public synchronized void setCooldownSeconds(double cooldownSeconds) {
        this.cooldownSeconds = Math.max(0D, cooldownSeconds);
    }

    public synchronized List<String> hologram() {
        return new ArrayList<>(hologram);
    }

    public synchronized void setHologram(List<String> lines) {
        hologram.clear();
        if (lines != null) {
            hologram.addAll(lines);
        }
    }

    public synchronized List<NpcAction> actions() {
        return new ArrayList<>(actions);
    }

    public synchronized void setActions(List<NpcAction> list) {
        actions.clear();
        if (list != null) {
            actions.addAll(list);
        }
    }

    public synchronized Map<EquipmentSlot, ItemStack> equipment() {
        Map<EquipmentSlot, ItemStack> copy = new EnumMap<>(EquipmentSlot.class);
        for (Map.Entry<EquipmentSlot, ItemStack> entry : equipment.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().clone());
        }
        return copy;
    }

    public synchronized void setEquipment(EquipmentSlot slot, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            equipment.remove(slot);
        } else {
            equipment.put(slot, item.clone());
        }
    }
}

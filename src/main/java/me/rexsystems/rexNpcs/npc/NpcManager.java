package me.rexsystems.rexNpcs.npc;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexNpcs.RexNpcs;
import me.rexsystems.rexNpcs.action.ActionRunner;
import me.rexsystems.rexNpcs.action.ClickType;
import me.rexsystems.rexNpcs.action.NpcAction;
import me.rexsystems.rexNpcs.config.Settings;
import me.rexsystems.rexNpcs.skin.SkinProfiles;
import me.rexsystems.rexNpcs.util.MessageService;
import me.rexsystems.rexNpcs.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.TimeUnit;

/**
 * Keeps NPC definitions and their spawned entities in sync.
 * <p>
 * NPC entities are never saved with the world. They are spawned from npcs.yml whenever their
 * chunk is loaded, which keeps the data file as the single source of truth and works the same
 * on Paper and Folia (spawning always happens on the region that owns the location).
 */
public final class NpcManager {

    private static final long ENSURE_PERIOD_TICKS = 100L;

    private final RexNpcs plugin;
    private final NpcStore store;
    private final NamespacedKey key;
    private final Map<String, NpcDefinition> definitions = new ConcurrentSkipListMap<>();
    private final Map<String, LiveNpc> live = new ConcurrentHashMap<>();
    private final Map<String, Long> lastClick = new ConcurrentHashMap<>();
    private final Map<String, Long> lastUse = new ConcurrentHashMap<>();
    private ScheduledTask ensureTask;

    public NpcManager(RexNpcs plugin) {
        this.plugin = plugin;
        this.store = new NpcStore(plugin);
        this.key = new NamespacedKey(plugin, "npc");
    }

    public NamespacedKey key() {
        return key;
    }

    public void start() {
        load();
        ensureTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> ensureAll(), 20L, ENSURE_PERIOD_TICKS);
    }

    public void shutdown() {
        if (ensureTask != null) {
            ensureTask.cancel();
        }
        store.save(definitions.values());
        for (LiveNpc npc : new ArrayList<>(live.values())) {
            removeNow(npc);
        }
        live.clear();
    }

    public int reload() {
        for (String id : new ArrayList<>(live.keySet())) {
            despawn(id);
        }
        load();
        ensureAll();
        return definitions.size();
    }

    private void load() {
        definitions.clear();
        definitions.putAll(store.load());
    }

    public void saveAsync() {
        Bukkit.getAsyncScheduler().runNow(plugin, task -> store.save(definitions.values()));
    }

    // ---------------------------------------------------------------- definitions

    public NpcDefinition get(String id) {
        return definitions.get(NpcIds.normalize(id));
    }

    public Collection<NpcDefinition> all() {
        return definitions.values();
    }

    public List<String> ids() {
        return new ArrayList<>(definitions.keySet());
    }

    public boolean add(NpcDefinition npc) {
        if (definitions.putIfAbsent(npc.id(), npc) != null) {
            return false;
        }
        saveAsync();
        spawnIfLoaded(npc);
        return true;
    }

    public boolean remove(String id) {
        NpcDefinition removed = definitions.remove(NpcIds.normalize(id));
        if (removed == null) {
            return false;
        }
        despawn(removed.id());
        saveAsync();
        return true;
    }

    /** Saves the definition and respawns its entities so every change shows at once. */
    public void changed(NpcDefinition npc) {
        saveAsync();
        despawn(npc.id());
        spawnIfLoaded(npc);
    }

    // ---------------------------------------------------------------- spawning

    private void ensureAll() {
        for (NpcDefinition npc : definitions.values()) {
            LiveNpc current = live.get(npc.id());
            if (current == null || current.gone) {
                spawnIfLoaded(npc);
            }
        }
    }

    public void spawnIfLoaded(NpcDefinition npc) {
        Location location = npc.location();
        if (location == null) {
            return;
        }
        SchedulerUtils.runAtLocation(plugin, location, () -> {
            World world = location.getWorld();
            if (world == null || !world.isChunkLoaded(npc.chunkX(), npc.chunkZ())) {
                return;
            }
            if (definitions.get(npc.id()) != npc) {
                return;
            }
            LiveNpc current = live.get(npc.id());
            if (current != null && !current.gone) {
                return;
            }
            spawn(npc.copy(), location);
        });
    }

    /** Runs on the region thread that owns the location. */
    private void spawn(NpcDefinition npc, Location location) {
        clearLeftovers(location, npc.id());
        Settings settings = plugin.settings();
        Mannequin body = location.getWorld().spawn(location, Mannequin.class, mannequin -> configure(mannequin, npc));
        LiveNpc spawned = new LiveNpc(npc.id(), body);
        LiveNpc previous = live.put(npc.id(), spawned);
        if (previous != null && !previous.gone) {
            removeLater(previous);
        }

        List<String> lines = npc.hologram();
        if (!lines.isEmpty()) {
            double base = location.getY() + poseHeight(npc.pose()) + settings.hologramOffset();
            if (npc.name() != null) {
                base += 0.3D;
            }
            if (npc.description() != null) {
                base += 0.27D;
            }
            for (int i = 0; i < lines.size(); i++) {
                double y = base + (lines.size() - 1 - i) * settings.hologramSpacing();
                Location at = new Location(location.getWorld(), location.getX(), y, location.getZ());
                String text = lines.get(i);
                TextDisplay display = location.getWorld().spawn(at, TextDisplay.class, line -> configureLine(line, npc.id(), text, settings));
                spawned.holograms.add(display);
            }
        }

        if (npc.lookAtPlayers()) {
            float baseYaw = npc.yaw();
            float basePitch = npc.pitch();
            spawned.lookTask = body.getScheduler().runAtFixedRate(plugin,
                    task -> look(spawned, baseYaw, basePitch),
                    () -> spawned.gone = true,
                    1L, settings.lookIntervalTicks());
        }
    }

    private void configure(Mannequin mannequin, NpcDefinition npc) {
        mannequin.getPersistentDataContainer().set(key, PersistentDataType.STRING, npc.id());
        mannequin.setPersistent(false);
        mannequin.setRemoveWhenFarAway(false);
        mannequin.setImmovable(true);
        mannequin.setGravity(false);
        mannequin.setSilent(true);
        mannequin.setCollidable(false);
        mannequin.setGlowing(npc.glowing());

        if (npc.name() != null) {
            mannequin.customName(MessageService.parse(npc.name()));
            mannequin.setCustomNameVisible(true);
        } else {
            mannequin.customName(null);
            mannequin.setCustomNameVisible(false);
        }
        mannequin.setDescription(npc.description() == null ? null : MessageService.parse(npc.description()));

        ResolvableProfile profile = SkinProfiles.build(npc.id(), npc.skin());
        if (profile != null) {
            mannequin.setProfile(profile);
        }

        EntityEquipment equipment = mannequin.getEquipment();
        for (Map.Entry<EquipmentSlot, ItemStack> entry : npc.equipment().entrySet()) {
            equipment.setItem(entry.getKey(), entry.getValue());
            try {
                equipment.setDropChance(entry.getKey(), 0F);
            } catch (RuntimeException ignored) {
                // Only mobs have drop chances; NPCs never die anyway.
            }
        }

        Pose pose = npc.pose();
        if (pose != Pose.STANDING && Mannequin.validPoses().contains(pose)) {
            mannequin.setPose(pose, true);
        }
        mannequin.setRotation(npc.yaw(), npc.pitch());
        mannequin.setBodyYaw(npc.yaw());
    }

    private void configureLine(TextDisplay display, String id, String text, Settings settings) {
        display.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        display.setPersistent(false);
        display.setBillboard(Display.Billboard.CENTER);
        display.text(MessageService.parse(text));
        display.setShadowed(settings.hologramShadow());
        display.setSeeThrough(false);
        if (settings.hologramBackground()) {
            display.setDefaultBackground(true);
        } else {
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        }
    }

    private void clearLeftovers(Location location, String id) {
        for (Entity entity : location.getWorld().getNearbyEntities(location, 2D, 6D, 2D)) {
            String tagged = entity.getPersistentDataContainer().get(key, PersistentDataType.STRING);
            if (id.equals(tagged)) {
                entity.remove();
            }
        }
    }

    static double poseHeight(Pose pose) {
        return switch (pose) {
            case SNEAKING -> 1.5D;
            case SLEEPING, SWIMMING, FALL_FLYING, SPIN_ATTACK -> 0.6D;
            default -> 1.8D;
        };
    }

    /** Runs on the mannequin's own thread. */
    private void look(LiveNpc npc, float baseYaw, float basePitch) {
        Mannequin body = npc.body;
        if (!body.isValid()) {
            return;
        }
        Settings settings = plugin.settings();
        Location eye = body.getEyeLocation();
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player player : body.getWorld().getNearbyPlayers(eye, settings.lookRange())) {
            if (player.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
                continue;
            }
            double distance = player.getLocation().distanceSquared(eye);
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        if (nearest == null) {
            Location current = body.getLocation();
            if (settings.resetRotation() && (current.getYaw() != baseYaw || current.getPitch() != basePitch)) {
                body.setRotation(baseYaw, basePitch);
            }
            return;
        }
        Location target = nearest.getEyeLocation();
        double dx = target.getX() - eye.getX();
        double dy = target.getY() - eye.getY();
        double dz = target.getZ() - eye.getZ();
        body.setRotation(LookMath.yaw(dx, dz), LookMath.pitch(dx, dy, dz));
    }

    // ---------------------------------------------------------------- despawning

    public void despawn(String id) {
        LiveNpc npc = live.remove(id);
        if (npc != null) {
            removeLater(npc);
        }
    }

    private void removeLater(LiveNpc npc) {
        npc.gone = true;
        ScheduledTask task = npc.lookTask;
        if (task != null) {
            task.cancel();
        }
        npc.body.getScheduler().run(plugin, t -> npc.body.remove(), null);
        for (Entity line : npc.holograms) {
            line.getScheduler().run(plugin, t -> line.remove(), null);
        }
    }

    private void removeNow(LiveNpc npc) {
        npc.gone = true;
        try {
            npc.body.remove();
            for (Entity line : npc.holograms) {
                line.remove();
            }
        } catch (Throwable ignored) {
            // On Folia, entities cannot be touched from the shutdown thread. They are not saved anyway.
        }
    }

    /** Called when a tagged entity leaves the world (chunk unload, kill, plugin reload). */
    public void onEntityRemoved(Entity entity, String id) {
        LiveNpc npc = live.get(id);
        if (npc == null || !npc.bodyId.equals(entity.getUniqueId())) {
            return;
        }
        live.remove(id, npc);
        removeLater(npc);
    }

    public String idOf(Entity entity) {
        if (entity == null) {
            return null;
        }
        return entity.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    // ---------------------------------------------------------------- clicks

    /** Runs on the clicking player's thread. */
    public void click(Player player, String id, ClickType type) {
        NpcDefinition npc = definitions.get(id);
        if (npc == null) {
            return;
        }
        Settings settings = plugin.settings();
        long now = System.currentTimeMillis();
        String clickKey = player.getUniqueId() + ":" + id;
        Long previousClick = lastClick.put(clickKey, now);
        if (previousClick != null && now - previousClick < settings.clickDebounceMillis()) {
            return;
        }

        String permission = npc.permission();
        if (permission != null && !player.hasPermission(permission)) {
            MessageService.send(player, settings.prefixed("no-access"), Map.of("npc", id));
            return;
        }

        List<NpcAction> matching = new ArrayList<>();
        for (NpcAction action : npc.actions()) {
            if (action.click().matches(type)) {
                matching.add(action);
            }
        }
        if (matching.isEmpty()) {
            return;
        }

        long cooldownMillis = (long) (npc.cooldownSeconds() * 1000D);
        if (cooldownMillis > 0) {
            Long previousUse = lastUse.get(clickKey);
            if (previousUse != null && now - previousUse < cooldownMillis) {
                long left = TimeUnit.MILLISECONDS.toSeconds(cooldownMillis - (now - previousUse) + 999L);
                MessageService.send(player, settings.prefixed("cooldown"), Map.of("seconds", Long.toString(left)));
                return;
            }
            lastUse.put(clickKey, now);
        }
        ActionRunner.run(plugin, player, npc, matching);
    }

    public void forget(UUID player) {
        String prefix = player + ":";
        lastClick.keySet().removeIf(entry -> entry.startsWith(prefix));
        long now = System.currentTimeMillis();
        lastUse.entrySet().removeIf(entry -> entry.getKey().startsWith(prefix) && now - entry.getValue() > maxCooldownMillis());
    }

    private long maxCooldownMillis() {
        double max = 0D;
        for (NpcDefinition npc : definitions.values()) {
            max = Math.max(max, npc.cooldownSeconds());
        }
        return (long) (max * 1000D);
    }
}

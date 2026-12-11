package me.rexsystems.rexNpcs.npc;

import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import me.rexsystems.rexNpcs.action.ClickType;
import org.bukkit.Chunk;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class NpcListener implements Listener {

    private final NpcManager manager;

    public NpcListener(NpcManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = false)
    public void onInteract(PlayerInteractEntityEvent event) {
        handleRightClick(event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = false)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        handleRightClick(event);
    }

    private void handleRightClick(PlayerInteractEntityEvent event) {
        String id = manager.idOf(event.getRightClicked());
        if (id == null) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        manager.click(event.getPlayer(), id, ClickType.RIGHT);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = false)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        String id = manager.idOf(event.getAttacked());
        if (id == null) {
            return;
        }
        event.setCancelled(true);
        manager.click(event.getPlayer(), id, ClickType.LEFT);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (manager.idOf(event.getEntity()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveFromWorldEvent event) {
        Entity entity = event.getEntity();
        String id = manager.idOf(entity);
        if (id != null) {
            manager.onEntityRemoved(entity, id);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        String world = chunk.getWorld().getName();
        for (NpcDefinition npc : manager.all()) {
            if (npc.chunkX() == chunk.getX() && npc.chunkZ() == chunk.getZ() && world.equals(npc.worldName())) {
                manager.spawnIfLoaded(npc);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        manager.forget(event.getPlayer().getUniqueId());
    }
}

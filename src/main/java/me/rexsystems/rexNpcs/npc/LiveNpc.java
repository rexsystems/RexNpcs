package me.rexsystems.rexNpcs.npc;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/** The spawned entities of one NPC. Each entity is only touched through its own scheduler. */
final class LiveNpc {

    final String id;
    final Mannequin body;
    final UUID bodyId;
    final List<Entity> holograms = new CopyOnWriteArrayList<>();
    volatile ScheduledTask lookTask;
    volatile boolean gone;

    LiveNpc(String id, Mannequin body) {
        this.id = id;
        this.body = body;
        this.bodyId = body.getUniqueId();
    }
}

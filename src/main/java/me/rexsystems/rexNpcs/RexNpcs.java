package me.rexsystems.rexNpcs;

import me.rexsystems.rexNpcs.action.ActionRunner;
import me.rexsystems.rexNpcs.command.NpcCommand;
import me.rexsystems.rexNpcs.config.ConfigManager;
import me.rexsystems.rexNpcs.config.Settings;
import me.rexsystems.rexNpcs.npc.NpcListener;
import me.rexsystems.rexNpcs.npc.NpcManager;
import org.bukkit.command.PluginCommand;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

public final class RexNpcs extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36004;

    private ConfigManager configManager;
    private NpcManager npcs;

    @Override
    public void onEnable() {
        if (!mannequinsAvailable()) {
            getLogger().severe("RexNpcs needs Paper, Purpur or Folia 1.21.9 or newer (mannequin entities). Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.configManager = new ConfigManager(this);
        this.configManager.load();

        getServer().getMessenger().registerOutgoingPluginChannel(this, ActionRunner.PROXY_CHANNEL);

        this.npcs = new NpcManager(this);
        getServer().getPluginManager().registerEvents(new NpcListener(npcs), this);
        npcs.start();

        NpcCommand command = new NpcCommand(this);
        PluginCommand pluginCommand = getCommand("rexnpcs");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        new Metrics(this, BSTATS_PLUGIN_ID);
        getLogger().info("RexNpcs enabled with " + npcs.all().size() + " NPC(s).");
    }

    @Override
    public void onDisable() {
        if (npcs != null) {
            npcs.shutdown();
        }
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);
        getLogger().info("RexNpcs disabled.");
    }

    public int reloadPlugin() {
        configManager.reload();
        return npcs.reload();
    }

    public Settings settings() {
        return configManager.settings();
    }

    public NpcManager npcs() {
        return npcs;
    }

    private static boolean mannequinsAvailable() {
        try {
            Class.forName("org.bukkit.entity.Mannequin");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }
}

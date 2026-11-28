/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.listeners;

import com.newseasons.NewSeasonsPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerListener
implements Listener {
    private final NewSeasonsPlugin plugin;

    public PlayerListener(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent playerJoinEvent) {
        if (this.plugin.getConfig().getBoolean("general.enable-ambient-effects", true) && this.plugin.getSeasonalEffectsManager() != null) {
            this.plugin.getSeasonalEffectsManager().enableEffectsForPlayer(playerJoinEvent.getPlayer().getUniqueId());
        }
    }
}


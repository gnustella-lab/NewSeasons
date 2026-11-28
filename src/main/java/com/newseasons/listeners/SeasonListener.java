/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.listeners;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

public class SeasonListener
implements Listener {
    private final NewSeasonsPlugin plugin;
    private static final int MAX_SHELTER_CHECK_HEIGHT = 20;

    public SeasonListener(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @EventHandler
    public void onBlockGrow(BlockGrowEvent blockGrowEvent) {
        Season season;
        Block block = blockGrowEvent.getBlock();
        if (!this.plugin.isWorldEnabled(block.getWorld()) || !this.plugin.getConfig().getBoolean("general.enable-crop-modifiers", true)) {
            return;
        }
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(block.getWorld());
        if (seasonData.isEnabled() && (season = seasonData.getCurrentSeason()) == Season.WINTER) {
            boolean bl = false;
            int n = Math.min(block.getY() + 20, block.getWorld().getMaxHeight());
            for (int i = block.getY() + 1; i < n; ++i) {
                Block block2 = block.getWorld().getBlockAt(block.getX(), i, block.getZ());
                if (block2.getType() == Material.AIR) continue;
                bl = true;
                break;
            }
            if (!bl) {
                blockGrowEvent.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onWeatherChange(WeatherChangeEvent weatherChangeEvent) {
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(weatherChangeEvent.getWorld());
        if (this.plugin.isWorldEnabled(weatherChangeEvent.getWorld()) && seasonData.isEnabled()) {
            Season season = seasonData.getCurrentSeason();
            if (season == Season.SUMMER && weatherChangeEvent.toWeatherState()) {
                weatherChangeEvent.setCancelled(true);
            }
            if (season == Season.WINTER && !weatherChangeEvent.toWeatherState() && Math.random() < 0.3) {
                weatherChangeEvent.setCancelled(true);
                weatherChangeEvent.getWorld().setStorm(true);
            }
        }
    }

    @EventHandler
    public void onBlockForm(BlockFormEvent blockFormEvent) {
        if (!this.plugin.isWorldEnabled(blockFormEvent.getBlock().getWorld())) {
            return;
        }
        SeasonData seasonData = this.plugin.getSeasonManager().getSeasonData(blockFormEvent.getBlock().getWorld());
        if (!seasonData.isEnabled()) {
            return;
        }
        Season season = seasonData.getCurrentSeason();
        Material newType = blockFormEvent.getNewState().getType();
        if (!(newType != Material.ICE || season == Season.WINTER && this.plugin.getBiomeColorManager().shouldFreezeInWinter(blockFormEvent.getBlock().getBiome()))) {
            blockFormEvent.setCancelled(true);
            return;
        }
        if (newType == Material.SNOW && !this.plugin.getBiomeColorManager().shouldSnow(blockFormEvent.getBlock().getBiome(), season)) {
            blockFormEvent.setCancelled(true);
        }
    }
}


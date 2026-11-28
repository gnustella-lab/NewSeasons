/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons;

import com.newseasons.commands.EffectsCommand;
import com.newseasons.commands.NSCommand;
import com.newseasons.commands.SeasonCommand;
import com.newseasons.commands.StatsCommand;
import com.newseasons.commands.ToggleSeasonColorsCommand;
import com.newseasons.commands.ToggleTemperatureCommand;
import com.newseasons.listeners.PlayerListener;
import com.newseasons.listeners.SeasonListener;
import com.newseasons.managers.BiomeColorManager;
import com.newseasons.managers.CalendarManager;
import com.newseasons.managers.CropGrowthManager;
import com.newseasons.managers.DayNightCycleManager;
import com.newseasons.managers.EventManager;
import com.newseasons.managers.PlayerStatsManager;
import com.newseasons.managers.SeasonManager;
import com.newseasons.managers.SeasonalEffectsManager;
import com.newseasons.managers.SeasonalMobManager;
import com.newseasons.managers.TemperatureManager;
import java.io.File;
import java.util.List;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class NewSeasonsPlugin
extends JavaPlugin {
    private SeasonManager seasonManager;
    private TemperatureManager temperatureManager;
    private BiomeColorManager biomeColorManager;
    private EventManager eventManager;
    private CalendarManager calendarManager;
    private SeasonalMobManager seasonalMobManager;
    private CropGrowthManager cropGrowthManager;
    private SeasonalEffectsManager seasonalEffectsManager;
    private DayNightCycleManager dayNightCycleManager;
    private PlayerStatsManager playerStatsManager;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.saveBundledResources();
        this.calendarManager = new CalendarManager(this);
        this.biomeColorManager = new BiomeColorManager(this);
        this.seasonManager = new SeasonManager(this);
        this.temperatureManager = new TemperatureManager(this);
        this.eventManager = new EventManager(this);
        this.seasonalMobManager = new SeasonalMobManager(this);
        this.cropGrowthManager = new CropGrowthManager(this);
        this.seasonalEffectsManager = new SeasonalEffectsManager(this);
        this.dayNightCycleManager = new DayNightCycleManager(this);
        this.playerStatsManager = new PlayerStatsManager(this);
        this.registerCommand("season", new SeasonCommand(this));
        this.registerCommand("toggleseasoncolors", new ToggleSeasonColorsCommand(this));
        this.registerCommand("toggletemperature", new ToggleTemperatureCommand(this));
        this.registerCommand("ns", new NSCommand(this));
        this.registerCommand("stats", new StatsCommand(this));
        this.registerCommand("effects", new EffectsCommand(this));
        this.getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        this.getServer().getPluginManager().registerEvents(new SeasonListener(this), this);
        this.getServer().getPluginManager().registerEvents(this.seasonalMobManager, this);
        this.getServer().getPluginManager().registerEvents(this.cropGrowthManager, this);
        this.getServer().getPluginManager().registerEvents(this.playerStatsManager, this);
        this.seasonManager.startSeasonTick();
        this.temperatureManager.startTemperatureUpdates();
        this.getLogger().info("NewSeasons plugin has been enabled!");
    }

    @Override
    public void onDisable() {
        if (this.seasonManager != null) {
            this.seasonManager.saveData();
        }
        if (this.playerStatsManager != null) {
            this.playerStatsManager.saveAllPlayerStats();
        }
        this.getLogger().info("NewSeasons plugin has been disabled!");
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = this.getCommand(name);
        if (command == null) {
            this.getLogger().warning("Command '" + name + "' is missing from plugin.yml.");
            return;
        }
        command.setExecutor(executor);
    }

    private void saveBundledResources() {
        String[] resources = new String[]{"calendar.yml", "events.yml", "temperature.yml", "weather.yml", "crops.yml", "mobs.yml", "biomeConfiguration/badlands_deserts.yml", "biomeConfiguration/forests.yml", "biomeConfiguration/jungles.yml", "biomeConfiguration/oceans_beaches.yml", "biomeConfiguration/plains_meadows.yml", "biomeConfiguration/rivers_shores.yml", "biomeConfiguration/savannas_hills.yml", "biomeConfiguration/swamps_mangroves.yml", "biomeConfiguration/taigas_snowy.yml", "terralith configuration/biomeConfiguration/badlands_deserts.yml", "terralith configuration/biomeConfiguration/forests.yml", "terralith configuration/biomeConfiguration/jungles.yml", "terralith configuration/biomeConfiguration/oceans_beaches.yml", "terralith configuration/biomeConfiguration/plains_meadows.yml", "terralith configuration/biomeConfiguration/rivers_shores.yml", "terralith configuration/biomeConfiguration/savannas_hills.yml", "terralith configuration/biomeConfiguration/swamps_mangroves.yml", "terralith configuration/biomeConfiguration/taigas_snowy.yml"};
        for (String resource : resources) {
            File target;
            if (this.getResource(resource) == null || (target = new File(this.getDataFolder(), resource)).exists()) continue;
            this.saveResource(resource, false);
        }
    }

    public boolean isWorldEnabled(World world) {
        List<String> enabledWorlds = this.getConfig().getStringList("general.enabled-worlds");
        return enabledWorlds.isEmpty() || enabledWorlds.contains(world.getName());
    }

    public SeasonManager getSeasonManager() {
        return this.seasonManager;
    }

    public TemperatureManager getTemperatureManager() {
        return this.temperatureManager;
    }

    public BiomeColorManager getBiomeColorManager() {
        return this.biomeColorManager;
    }

    public EventManager getEventManager() {
        return this.eventManager;
    }

    public CalendarManager getCalendarManager() {
        return this.calendarManager;
    }

    public SeasonalMobManager getSeasonalMobManager() {
        return this.seasonalMobManager;
    }

    public CropGrowthManager getCropGrowthManager() {
        return this.cropGrowthManager;
    }

    public SeasonalEffectsManager getSeasonalEffectsManager() {
        return this.seasonalEffectsManager;
    }

    public DayNightCycleManager getDayNightCycleManager() {
        return this.dayNightCycleManager;
    }

    public PlayerStatsManager getPlayerStatsManager() {
        return this.playerStatsManager;
    }
}


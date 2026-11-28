/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class EventManager {
    private final NewSeasonsPlugin plugin;
    private FileConfiguration eventsConfig;

    public EventManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.loadEvents();
    }

    private void loadEvents() {
        File file = new File(this.plugin.getDataFolder(), "events.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            }
            catch (Exception exception) {
                this.plugin.getLogger().warning("Could not create events.yml: " + exception.getMessage());
            }
        }
        this.eventsConfig = YamlConfiguration.loadConfiguration(file);
    }

    public List<String> getActiveEvents(String string, int n, int n2) {
        ArrayList<String> arrayList = new ArrayList<String>();
        if (!this.eventsConfig.contains("events")) {
            return arrayList;
        }
        ConfigurationSection configurationSection = this.eventsConfig.getConfigurationSection("events");
        if (configurationSection == null) {
            return arrayList;
        }
        for (String string2 : configurationSection.getKeys(false)) {
            String string3 = "events." + string2;
            int n3 = this.eventsConfig.getInt(string3 + ".day", -1);
            int n4 = this.eventsConfig.getInt(string3 + ".month", -1);
            if (n3 != -1 && n3 != n || n4 != -1 && n4 != n2) continue;
            String string4 = this.eventsConfig.getString(string3 + ".name", string2);
            arrayList.add(string4);
        }
        return arrayList;
    }
}


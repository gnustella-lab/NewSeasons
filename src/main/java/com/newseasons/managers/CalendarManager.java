/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class CalendarManager {
    private final NewSeasonsPlugin plugin;
    private FileConfiguration calendarConfig;

    public CalendarManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.loadCalendar();
    }

    private void loadCalendar() {
        File file = new File(this.plugin.getDataFolder(), "calendar.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
                this.calendarConfig = YamlConfiguration.loadConfiguration(file);
                this.calendarConfig.set("daysPerMonth", 30);
                this.calendarConfig.set("daysPerSeason", 90);
                this.calendarConfig.set("months", Arrays.asList("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"));
                this.calendarConfig.save(file);
            }
            catch (Exception exception) {
                this.plugin.getLogger().warning("Could not create calendar.yml: " + exception.getMessage());
            }
        } else {
            this.calendarConfig = YamlConfiguration.loadConfiguration(file);
        }
    }

    public String getMonthName(int n) {
        List<String> list = this.calendarConfig.getStringList("months");
        return n > 0 && n <= list.size() ? list.get(n - 1) : "Month " + n;
    }

    public int getDaysInMonth(int n) {
        return this.calendarConfig.getInt("daysPerMonth", 30);
    }

    public int getDaysInSeason() {
        return this.calendarConfig.getInt("daysPerSeason", this.calendarConfig.getInt("calendar.seasonDays", 90));
    }
}


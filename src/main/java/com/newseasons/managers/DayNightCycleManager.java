/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.managers;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.models.Season;
import com.newseasons.models.SeasonData;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

public class DayNightCycleManager {
    private final NewSeasonsPlugin plugin;
    private final Map<Season, Integer> dayLengths;
    private final Map<Season, Integer> nightLengths;
    private final Map<String, Long> worldTimeOffsets;
    private final Map<String, Boolean> worldsManaged;
    private static final int STANDARD_DAY_LENGTH = 12000;
    private static final int STANDARD_NIGHT_LENGTH = 12000;
    private static final int FULL_CYCLE = 24000;

    public DayNightCycleManager(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
        this.dayLengths = new HashMap<Season, Integer>();
        this.nightLengths = new HashMap<Season, Integer>();
        this.worldTimeOffsets = new HashMap<String, Long>();
        this.worldsManaged = new HashMap<String, Boolean>();
        this.initializeDayNightLengths();
        this.startDayNightCycle();
    }

    private void initializeDayNightLengths() {
        this.dayLengths.put(Season.WINTER, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.winter-day-length", 7)));
        this.nightLengths.put(Season.WINTER, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.winter-night-length", 13)));
        this.dayLengths.put(Season.SPRING, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.spring-day-length", 10)));
        this.nightLengths.put(Season.SPRING, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.spring-night-length", 10)));
        this.dayLengths.put(Season.SUMMER, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.summer-day-length", 13)));
        this.nightLengths.put(Season.SUMMER, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.summer-night-length", 7)));
        this.dayLengths.put(Season.FALL, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.fall-day-length", 9)));
        this.nightLengths.put(Season.FALL, this.minutesToTicks(this.plugin.getConfig().getInt("day-night.fall-night-length", 11)));
    }

    private int minutesToTicks(int minutes) {
        return Math.max(1, minutes) * 1200;
    }

    private void startDayNightCycle() {
        new BukkitRunnable(){

            @Override
            public void run() {
                for (World world : DayNightCycleManager.this.plugin.getServer().getWorlds()) {
                    SeasonData seasonData;
                    if (!DayNightCycleManager.this.plugin.isWorldEnabled(world) || !(seasonData = DayNightCycleManager.this.plugin.getSeasonManager().getSeasonData(world)).isEnabled() || !DayNightCycleManager.this.shouldManageDayNightCycle(world)) continue;
                    DayNightCycleManager.this.updateWorldTime(world, seasonData.getCurrentSeason());
                }
            }
        }.runTaskTimer(this.plugin, 0L, 20L);
    }

    private boolean shouldManageDayNightCycle(World world) {
        if (!this.plugin.getConfig().getBoolean("general.enable-day-night-cycle", true)) {
            return false;
        }
        return this.worldsManaged.getOrDefault(world.getName(), true);
    }

    private void updateWorldTime(World world, Season season) {
        long l;
        long l2;
        long l3 = world.getTime();
        long l4 = l3 % 24000L;
        int n = this.dayLengths.get((Object)season);
        int n2 = this.nightLengths.get((Object)season);
        int n3 = n + n2;
        long l5 = this.calculateAdjustedTime(l4, n, n2);
        String string = world.getName();
        if (!this.worldTimeOffsets.containsKey(string)) {
            this.worldTimeOffsets.put(string, 0L);
        }
        if (Math.abs(l2 = (l = l5 + (l3 - l3 % 24000L)) - l3) > 100L) {
            long l6 = Math.max(1L, Math.abs(l2) / 10L);
            if (l2 > 0L) {
                world.setTime(l3 + l6);
            } else {
                world.setTime(l3 - l6);
            }
        }
        this.applySeasonalTimeEffects(world, season, l4, n, n2);
    }

    private long calculateAdjustedTime(long l, int n, int n2) {
        boolean bl = l < 12000L;
        boolean bl2 = bl;
        if (bl) {
            double d = (double)l / 12000.0;
            return (long)(d * (double)n);
        }
        double d = (double)(l - 12000L) / 12000.0;
        return (long)n + (long)(d * (double)n2);
    }

    private void applySeasonalTimeEffects(World world, Season season, long l, int n, int n2) {
        switch (season) {
            case WINTER: {
                if (l >= (long)n) break;
                this.applyWinterDayEffects(world);
                break;
            }
            case SUMMER: {
                if (l >= (long)n) break;
                this.applySummerDayEffects(world);
                break;
            }
            case SPRING: {
                if (l >= (long)n) break;
                this.applySpringDayEffects(world);
                break;
            }
            case FALL: {
                if (l >= (long)n) break;
                this.applyFallDayEffects(world);
            }
        }
    }

    private void applyWinterDayEffects(World world) {
        if (world.isClearWeather() && this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason() == Season.WINTER && Math.random() < 0.1) {
            world.setWeatherDuration(1200);
        }
    }

    private void applySummerDayEffects(World world) {
        if (world.hasStorm() && Math.random() < 0.2) {
            world.setStorm(false);
            world.setClearWeatherDuration(6000);
        }
    }

    private void applySpringDayEffects(World world) {
    }

    private void applyFallDayEffects(World world) {
    }

    public void enableDayNightManagement(World world) {
        this.worldsManaged.put(world.getName(), true);
    }

    public void disableDayNightManagement(World world) {
        this.worldsManaged.put(world.getName(), false);
        this.resetWorldTime(world);
    }

    public void resetWorldTime(World world) {
        long l = world.getTime();
        long l2 = l % 24000L;
        world.setTime(l - l2 + l2);
        this.worldTimeOffsets.remove(world.getName());
    }

    public int getDayLength(Season season) {
        return this.dayLengths.getOrDefault((Object)season, 12000);
    }

    public int getNightLength(Season season) {
        return this.nightLengths.getOrDefault((Object)season, 12000);
    }

    public void setDayLength(Season season, int n) {
        if (n > 0 && n < 24000) {
            this.dayLengths.put(season, n);
        }
    }

    public void setNightLength(Season season, int n) {
        if (n > 0 && n < 24000) {
            this.nightLengths.put(season, n);
        }
    }

    public String getDayNightInfo(Season season) {
        int n = this.getDayLength(season);
        int n2 = this.getNightLength(season);
        double d = (double)n / 1200.0;
        double d2 = (double)n2 / 1200.0;
        return String.format("Day: %.1f min, Night: %.1f min", d, d2);
    }

    public boolean isDay(World world) {
        Season season;
        int n;
        long l = world.getTime() % 24000L;
        return l < (long)(n = this.getDayLength(season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason()));
    }

    public boolean isNight(World world) {
        return !this.isDay(world);
    }

    public double getDayProgress(World world) {
        Season season;
        int n;
        long l = world.getTime() % 24000L;
        if (l < (long)(n = this.getDayLength(season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason()))) {
            return (double)l / (double)n;
        }
        return 1.0;
    }

    public double getNightProgress(World world) {
        long l = world.getTime() % 24000L;
        Season season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason();
        int n = this.getDayLength(season);
        int n2 = this.getNightLength(season);
        if (l >= (long)n) {
            return (double)(l - (long)n) / (double)n2;
        }
        return 0.0;
    }

    public void skipToNextTimeOfDay(World world) {
        long l = world.getTime();
        Season season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason();
        if (this.isDay(world)) {
            int n = this.getDayLength(season);
            long l2 = l - l % 24000L;
            world.setTime(l2 + (long)n);
        } else {
            long l3 = l - l % 24000L;
            world.setTime(l3 + 24000L);
        }
    }

    public void setTimeOfDay(World world, double d, boolean bl) {
        Season season = this.plugin.getSeasonManager().getSeasonData(world).getCurrentSeason();
        long l = world.getTime() - world.getTime() % 24000L;
        if (bl) {
            int n = this.getDayLength(season);
            long l2 = l + (long)(d * (double)n);
            world.setTime(l2);
        } else {
            int n = this.getDayLength(season);
            int n2 = this.getNightLength(season);
            long l3 = l + (long)n + (long)(d * (double)n2);
            world.setTime(l3);
        }
    }
}


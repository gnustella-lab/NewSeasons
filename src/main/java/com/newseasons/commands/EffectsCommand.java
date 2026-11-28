/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.commands;

import com.newseasons.NewSeasonsPlugin;
import com.newseasons.managers.SeasonalEffectsManager;
import com.newseasons.models.Season;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class EffectsCommand
implements CommandExecutor {
    private final NewSeasonsPlugin plugin;

    public EffectsCommand(NewSeasonsPlugin newSeasonsPlugin) {
        this.plugin = newSeasonsPlugin;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2;
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage("\u00a7cThis command can only be used by players!");
            return true;
        }
        Player player = (Player)commandSender;
        SeasonalEffectsManager seasonalEffectsManager = this.plugin.getSeasonalEffectsManager();
        if (stringArray.length == 0) {
            this.showHelp(player);
            return true;
        }
        switch (string2 = stringArray[0].toLowerCase()) {
            case "toggle": {
                this.toggleEffects(player, seasonalEffectsManager);
                break;
            }
            case "spawn": {
                if (stringArray.length < 2) {
                    player.sendMessage("\u00a7cUsage: /effects spawn <bloom/harvest/frost/warmth>");
                    return true;
                }
                this.spawnEffect(player, seasonalEffectsManager, stringArray[1]);
                break;
            }
            case "transition": {
                if (stringArray.length < 3) {
                    player.sendMessage("\u00a7cUsage: /effects transition <from_season> <to_season>");
                    return true;
                }
                this.playTransition(player, seasonalEffectsManager, stringArray[1], stringArray[2]);
                break;
            }
            case "status": {
                this.showStatus(player, seasonalEffectsManager);
                break;
            }
            default: {
                this.showHelp(player);
            }
        }
        return true;
    }

    private void toggleEffects(Player player, SeasonalEffectsManager seasonalEffectsManager) {
        boolean bl = seasonalEffectsManager.hasEffectsEnabled(player.getUniqueId());
        if (bl) {
            seasonalEffectsManager.disableEffectsForPlayer(player.getUniqueId());
            player.sendMessage("\u00a7c\u00a7l\u26a1 Seasonal Effects Disabled");
            player.sendMessage("\u00a77You will no longer see ambient seasonal particles and hear seasonal sounds.");
        } else {
            seasonalEffectsManager.enableEffectsForPlayer(player.getUniqueId());
            player.sendMessage("\u00a7a\u00a7l\u26a1 Seasonal Effects Enabled");
            player.sendMessage("\u00a77You will now see ambient seasonal particles and hear seasonal sounds!");
            Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
            seasonalEffectsManager.spawnCustomEffect(player.getLocation(), season, "default");
        }
    }

    private void spawnEffect(Player player, SeasonalEffectsManager seasonalEffectsManager, String string) {
        Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
        switch (string.toLowerCase()) {
            case "bloom": {
                seasonalEffectsManager.spawnCustomEffect(player.getLocation(), Season.SPRING, "bloom");
                player.sendMessage("\u00a7aSpawned the spring bloom effect.");
                break;
            }
            case "harvest": {
                seasonalEffectsManager.spawnCustomEffect(player.getLocation(), Season.FALL, "harvest");
                player.sendMessage("\u00a76Spawned the fall harvest effect.");
                break;
            }
            case "frost": {
                seasonalEffectsManager.spawnCustomEffect(player.getLocation(), Season.WINTER, "frost");
                player.sendMessage("\u00a7bSpawned the winter frost effect.");
                break;
            }
            case "warmth": {
                seasonalEffectsManager.spawnCustomEffect(player.getLocation(), Season.SUMMER, "warmth");
                player.sendMessage("\u00a7eSpawned the summer warmth effect.");
                break;
            }
            case "current": {
                seasonalEffectsManager.spawnCustomEffect(player.getLocation(), season, "default");
                player.sendMessage("\u00a77Spawned current season effect: " + season.getColor() + season.getDisplayName());
                break;
            }
            default: {
                player.sendMessage("\u00a7cInvalid effect type! Use: bloom, harvest, frost, warmth, or current");
            }
        }
    }

    private void playTransition(Player player, SeasonalEffectsManager seasonalEffectsManager, String string, String string2) {
        Season season = Season.fromString(string);
        Season season2 = Season.fromString(string2);
        if (season == null) {
            player.sendMessage("\u00a7cInvalid 'from' season! Use: spring, summer, fall, or winter");
            return;
        }
        if (season2 == null) {
            player.sendMessage("\u00a7cInvalid 'to' season! Use: spring, summer, fall, or winter");
            return;
        }
        if (season == season2) {
            player.sendMessage("\u00a7cFrom and to seasons cannot be the same!");
            return;
        }
        seasonalEffectsManager.playSeasonTransitionEffect(player.getWorld(), season, season2);
        player.sendMessage("\u00a77Playing transition effect: " + season.getColor() + season.getDisplayName() + " \u00a78\u2192 " + season2.getColor() + season2.getDisplayName());
    }

    private void showStatus(Player player, SeasonalEffectsManager seasonalEffectsManager) {
        boolean bl = seasonalEffectsManager.hasEffectsEnabled(player.getUniqueId());
        Season season = this.plugin.getSeasonManager().getSeasonData(player.getWorld()).getCurrentSeason();
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lSeasonal Effects Status");
        player.sendMessage("");
        player.sendMessage("\u00a77Personal Effects: " + (bl ? "\u00a7aEnabled" : "\u00a7cDisabled"));
        player.sendMessage("\u00a77Current Season: " + season.getColor() + season.getDisplayName());
        player.sendMessage("\u00a77World Effects: \u00a7aActive");
        player.sendMessage("");
        if (bl) {
            player.sendMessage("\u00a77You are currently experiencing:");
            player.sendMessage("\u00a77- Ambient seasonal particles");
            player.sendMessage("\u00a77- Seasonal sound effects");
            player.sendMessage("\u00a77- Environmental transformations");
        } else {
            player.sendMessage("\u00a77Use \u00a7e/effects toggle \u00a77to enable effects");
        }
        player.sendMessage("\u00a78\u00a7m                                    ");
    }

    private void showHelp(Player player) {
        player.sendMessage("\u00a78\u00a7m                                    ");
        player.sendMessage("\u00a76\u00a7lSeasonal Effects Commands");
        player.sendMessage("");
        player.sendMessage("\u00a7e/effects toggle \u00a77- Enable/disable personal effects");
        player.sendMessage("\u00a7e/effects status \u00a77- Show current effects status");
        player.sendMessage("\u00a7e/effects spawn <type> \u00a77- Spawn a specific effect");
        player.sendMessage("\u00a7e/effects transition <from> <to> \u00a77- Play transition effect");
        player.sendMessage("");
        player.sendMessage("\u00a77Effect types:");
        player.sendMessage("\u00a7a  bloom \u00a77- Spring blooming effect");
        player.sendMessage("\u00a76  harvest \u00a77- Fall harvest effect");
        player.sendMessage("\u00a7b  frost \u00a77- Winter frost effect");
        player.sendMessage("\u00a7e  warmth \u00a77- Summer warmth effect");
        player.sendMessage("\u00a77  current \u00a77- Current season effect");
        player.sendMessage("");
        player.sendMessage("\u00a77Seasons: \u00a7espring, summer, fall, winter");
        player.sendMessage("\u00a78\u00a7m                                    ");
    }
}


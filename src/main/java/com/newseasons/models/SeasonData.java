/*
 * Decompiled with CFR 0.152.
 */
package com.newseasons.models;

import com.newseasons.models.Season;

public class SeasonData {
    private Season currentSeason = Season.SPRING;
    private int year = 1;
    private int month = 1;
    private int day = 1;
    private int daysInSeason = 90;
    private int currentDayInSeason = 1;
    private boolean enabled = true;
    private boolean temperatureEnabled = true;
    private int daysPerMonth = 30;

    public Season getCurrentSeason() {
        return this.currentSeason;
    }

    public void setCurrentSeason(Season season) {
        this.currentSeason = season;
    }

    public int getYear() {
        return this.year;
    }

    public void setYear(int n) {
        this.year = n;
    }

    public int getMonth() {
        return this.month;
    }

    public void setMonth(int n) {
        this.month = n;
    }

    public int getDay() {
        return this.day;
    }

    public void setDay(int n) {
        this.day = n;
    }

    public int getDaysInSeason() {
        return this.daysInSeason;
    }

    public void setDaysInSeason(int n) {
        this.daysInSeason = n;
    }

    public int getCurrentDayInSeason() {
        return this.currentDayInSeason;
    }

    public void setCurrentDayInSeason(int n) {
        this.currentDayInSeason = n;
    }

    public int getDaysUntilNextSeason() {
        return this.daysInSeason - this.currentDayInSeason;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean bl) {
        this.enabled = bl;
    }

    public boolean isTemperatureEnabled() {
        return this.temperatureEnabled;
    }

    public void setTemperatureEnabled(boolean bl) {
        this.temperatureEnabled = bl;
    }

    public void advanceDay() {
        ++this.day;
        ++this.currentDayInSeason;
        if (this.currentDayInSeason > this.daysInSeason) {
            this.currentDayInSeason = 1;
            this.currentSeason = this.currentSeason.next();
        }
        if (this.day > this.daysPerMonth) {
            this.day = 1;
            ++this.month;
        }
        if (this.month > 12) {
            this.month = 1;
            ++this.year;
        }
    }

    public int getDaysPerMonth() {
        return this.daysPerMonth;
    }

    public void setDaysPerMonth(int n) {
        this.daysPerMonth = n;
    }
}


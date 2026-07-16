package com.example.landwarclaim.managers;

import com.example.landwarclaim.LandWarClaim;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.logging.Level;

public class ConfigManager {

    private final LandWarClaim plugin;
    private FileConfiguration config;

    // General Options
    private Material claimToolItem;
    private int claimBlocksAccrualRate;
    private int minClaimSize;
    private int maxClaimSize;

    // Team Options
    private int teamMaxSize;
    private boolean teamFriendlyFire;

    // War Options
    private double warDeclarationCost;
    private int warConsentTimeoutSeconds;
    private int warPrepareDurationSeconds;
    private int warActiveDurationSeconds;
    private String warBehaviorMode;
    private String temporaryTrustLevel;
    private boolean rollbackBlocksAfterWar;
    private int killsRequiredToWin;
    private Material warCoreBlockType;

    public ConfigManager(LandWarClaim plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        this.claimToolItem = Material.matchMaterial(config.getString("general.claim-tool-item", "GOLDEN_SHOVEL"));
        if (this.claimToolItem == null) this.claimToolItem = Material.GOLDEN_SHOVEL;

        this.claimBlocksAccrualRate = config.getInt("general.claim-blocks-accrual-rate", 10);
        this.minClaimSize = config.getInt("general.min-claim-size", 16);
        this.maxClaimSize = config.getInt("general.max-claim-size", 256);

        this.teamMaxSize = config.getInt("team.max-size", 10);
        this.teamFriendlyFire = config.getBoolean("team.friendly-fire", false);

        this.warDeclarationCost = config.getDouble("war.declaration-cost", 500.0);
        this.warConsentTimeoutSeconds = config.getInt("war.consent-timeout-seconds", 60);
        this.warPrepareDurationSeconds = config.getInt("war.prepare-duration-seconds", 120);
        this.warActiveDurationSeconds = config.getInt("war.war-active-duration-seconds", 1800);
        this.warBehaviorMode = config.getString("war.behavior-mode", "DISABLE_PROTECTION");
        this.temporaryTrustLevel = config.getString("war.temporary-trust-level", "CONTAINER");
        this.rollbackBlocksAfterWar = config.getBoolean("war.rollback-blocks-after-war", true);
        this.killsRequiredToWin = config.getInt("war.kills-required-to-win", 10);

        this.warCoreBlockType = Material.matchMaterial(config.getString("war.war-core-block-type", "OBSIDIAN"));
        if (this.warCoreBlockType == null) this.warCoreBlockType = Material.OBSIDIAN;
    }

    public synchronized void setAndSave(String path, Object value) {
        config.set(path, value);
        plugin.saveConfig();
        reload();
        plugin.getLogger().log(Level.INFO, "Config successfully updated: " + path + " -> " + value);
    }

    // Getters and Setters with corresponding storage persistence API
    public Material getClaimToolItem() { return claimToolItem; }
    public void setClaimToolItem(Material material) { setAndSave("general.claim-tool-item", material.name()); }

    public int getClaimBlocksAccrualRate() { return claimBlocksAccrualRate; }
    public void setClaimBlocksAccrualRate(int val) { setAndSave("general.claim-blocks-accrual-rate", val); }

    public int getMinClaimSize() { return minClaimSize; }
    public void setMinClaimSize(int val) { setAndSave("general.min-claim-size", val); }

    public int getMaxClaimSize() { return maxClaimSize; }
    public void setMaxClaimSize(int val) { setAndSave("general.max-claim-size", val); }

    public int getTeamMaxSize() { return teamMaxSize; }
    public void setTeamMaxSize(int val) { setAndSave("team.max-size", val); }

    public boolean isTeamFriendlyFire() { return teamFriendlyFire; }
    public void setTeamFriendlyFire(boolean val) { setAndSave("team.friendly-fire", val); }

    public double getWarDeclarationCost() { return warDeclarationCost; }
    public void setWarDeclarationCost(double val) { setAndSave("war.declaration-cost", val); }

    public int getWarConsentTimeoutSeconds() { return warConsentTimeoutSeconds; }
    public void setWarConsentTimeoutSeconds(int val) { setAndSave("war.consent-timeout-seconds", val); }

    public int getWarPrepareDurationSeconds() { return warPrepareDurationSeconds; }
    public void setWarPrepareDurationSeconds(int val) { setAndSave("war.prepare-duration-seconds", val); }

    public int getWarActiveDurationSeconds() { return warActiveDurationSeconds; }
    public void setWarActiveDurationSeconds(int val) { setAndSave("war.war-active-duration-seconds", val); }

    public String getWarBehaviorMode() { return warBehaviorMode; }
    public void setWarBehaviorMode(String val) { setAndSave("war.behavior-mode", val); }

    public String getTemporaryTrustLevel() { return temporaryTrustLevel; }
    public void setTemporaryTrustLevel(String val) { setAndSave("war.temporary-trust-level", val); }

    public boolean isRollbackBlocksAfterWar() { return rollbackBlocksAfterWar; }
    public void setRollbackBlocksAfterWar(boolean val) { setAndSave("war.rollback-blocks-after-war", val); }

    public int getKillsRequiredToWin() { return killsRequiredToWin; }
    public void setKillsRequiredToWin(int val) { setAndSave("war.kills-required-to-win", val); }

    public Material getWarCoreBlockType() { return warCoreBlockType; }
    public void setWarCoreBlockType(Material val) { setAndSave("war.war-core-block-type", val.name()); }
}
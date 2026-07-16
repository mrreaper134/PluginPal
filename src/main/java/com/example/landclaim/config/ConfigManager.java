package com.example.landclaim.config;

import com.example.landclaim.ClaimPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

/**
 * Central owner of config.yml.
 *
 * Design goals:
 *  - Every setting is readable through a typed getter (getInt, getBoolean, getString, getEnum...).
 *  - Every setting is writable through {@link #set(String, Object)}, which updates the live,
 *    in-memory config AND rewrites config.yml on disk WITHOUT nuking the hand-written comments
 *    that ship with the default file (Bukkit's YamlConfiguration#save() strips comments, so we
 *    do NOT use it for writes - we patch the raw text in place instead).
 *  - Anything holding onto a value (WarManager, ClaimManager, GUI...) can register a reload
 *    listener so config changes apply live with no restart.
 */
public class ConfigManager {

    private final ClaimPlugin plugin;
    private final File configFile;
    private YamlConfiguration yaml;

    // Guards concurrent GUI writes (multiple admins editing at once)
    private final ReentrantLock writeLock = new ReentrantLock();

    // Listeners fired after every successful set()/reload() so live systems can re-read values
    private final List<Consumer<ConfigManager>> reloadListeners = new ArrayList<>();

    // Cache of dotted-path -> resolved value type, purely to give callers a single access point
    private final ConcurrentHashMap<String, Object> cache = new ConcurrentHashMap<>();

    public ConfigManager(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.plugin.saveDefaultConfig(); // copies bundled config.yml on first run
        this.configFile = new File(plugin.getDataFolder(), "config.yml");
        reload();
    }

    // ------------------------------------------------------------------
    //  Loading / reloading
    // ------------------------------------------------------------------

    public void reload() {
        this.yaml = YamlConfiguration.loadConfiguration(configFile);
        cache.clear();
        for (Consumer<ConfigManager> listener : reloadListeners) {
            listener.accept(this);
        }
    }

    public void onReload(Consumer<ConfigManager> listener) {
        reloadListeners.add(listener);
    }

    // ------------------------------------------------------------------
    //  Typed getters (add one per config value you expose to callers)
    // ------------------------------------------------------------------

    public String getStorageType() { return yaml.getString("storage.type", "sqlite"); }
    public String getMysqlHost() { return yaml.getString("storage.mysql.host", "localhost"); }
    public int getMysqlPort() { return yaml.getInt("storage.mysql.port", 3306); }
    public String getMysqlDatabase() { return yaml.getString("storage.mysql.database", "landclaim"); }
    public String getMysqlUsername() { return yaml.getString("storage.mysql.username", "root"); }
    public String getMysqlPassword() { return yaml.getString("storage.mysql.password", ""); }
    public boolean getMysqlUseSSL() { return yaml.getBoolean("storage.mysql.useSSL", false); }
    public int getMysqlPoolSize() { return yaml.getInt("storage.mysql.pool-size", 10); }

    public String getClaimToolMaterial() { return yaml.getString("claims.tool-material", "GOLDEN_SHOVEL"); }
    public int getClaimBlocksPerHour() { return yaml.getInt("claims.blocks-per-hour", 100); }
    public int getStartingClaimBlocks() { return yaml.getInt("claims.starting-blocks", 200); }
    public int getMinClaimSize() { return yaml.getInt("claims.min-claim-size", 25); }
    public int getMaxClaimSize() { return yaml.getInt("claims.max-claim-size", 250000); }
    public int getMinClaimDimension() { return yaml.getInt("claims.min-claim-dimension", 5); }

    public int getTeamMaxSize() { return yaml.getInt("teams.max-size", 8); }
    public boolean getTeamFriendlyFire() { return yaml.getBoolean("teams.friendly-fire", false); }
    public int getTeamMinMembersForWar() { return yaml.getInt("teams.min-members-for-war", 1); }

    public double getWarDeclarationCostCurrency() { return yaml.getDouble("war.declaration-cost-currency", 0.0); }
    public int getWarDeclarationCostClaimBlocks() { return yaml.getInt("war.declaration-cost-claimblocks", 0); }
    public int getWarConsentTimeoutSeconds() { return yaml.getInt("war.consent-timeout-seconds", 60); }
    public int getWarPrepareDurationMinutes() { return yaml.getInt("war.prepare-duration-minutes", 30); }
    public int getWarActiveDurationMinutes() { return yaml.getInt("war.active-duration-minutes", 120); }
    public boolean getWarShowActionbarCountdown() { return yaml.getBoolean("war.show-actionbar-countdown", true); }
    public boolean getWarAnnounceCountdownOnLogin() { return yaml.getBoolean("war.announce-countdown-on-login", true); }

    public String getWarBehaviorMode() { return yaml.getString("war.behavior-mode", "TEMPORARY_TRUST"); }
    public String getWarTempTrustLevel() { return yaml.getString("war.temp-trust-level", "CONTAINER"); }
    public boolean getWarRollbackOnEnd() { return yaml.getBoolean("war.rollback-blocks-on-end", true); }

    public int getAttackerKillsRequired() { return yaml.getInt("war.victory.attacker-kills-required", 10); }
    public int getDefenderKillsRequired() { return yaml.getInt("war.victory.defender-kills-required", 15); }
    public String getWarCoreBlock() { return yaml.getString("war.victory.war-core-block", "RESPAWN_ANCHOR"); }
    public boolean getDefenderWinsOnTimeout() { return yaml.getBoolean("war.victory.defender-wins-on-timeout", true); }

    public String getGuiEditorTitle() { return yaml.getString("gui.editor-title", "&8&lWar & Claim Editor"); }
    public boolean getGuiConfirmDestructive() { return yaml.getBoolean("gui.confirm-destructive-actions", true); }

    /** Generic getter used by the GUI when it doesn't know the type ahead of time (renders as text). */
    public Object getRaw(String path) {
        return yaml.get(path);
    }

    // ------------------------------------------------------------------
    //  Writing - the important part.
    //  set() updates the in-memory YamlConfiguration immediately (so callers reading
    //  right after a GUI click see the new value), then asynchronously patches the
    //  on-disk file in place so comments/ordering survive, then fires reload listeners
    //  back on the main thread so live systems (WarManager, ClaimManager) pick it up.
    // ------------------------------------------------------------------

    public void set(String path, Object value) {
        writeLock.lock();
        try {
            yaml.set(path, value);
            cache.put(path, value);
        } finally {
            writeLock.unlock();
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                patchFileInPlace(path, value);
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to persist config key '" + path + "': " + e.getMessage());
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (Consumer<ConfigManager> listener : reloadListeners) {
                    listener.accept(this);
                }
            });
        });
    }

    /**
     * Rewrites config.yml on disk, replacing only the value token for the given dotted path,
     * leaving every comment line, blank line, and untouched key completely intact.
     *
     * This works by walking the YAML line-by-line, tracking the current key "stack" implied by
     * indentation (2 spaces per level, matching the shipped config.yml), and once the full dotted
     * path is matched, replacing everything after the ":" on that line with the new scalar value.
     */
    private void patchFileInPlace(String dottedPath, Object value) throws IOException {
        writeLock.lock();
        try {
            List<String> lines = Files.readAllLines(configFile.toPath(), StandardCharsets.UTF_8);
            String[] target = dottedPath.split("\\.");

            // stack[i] = key name found at indentation level i in the lines seen so far
            String[] stack = new String[target.length];
            int matchedDepth = 0; // how many leading segments of `target` currently match `stack`
            boolean patched = false;

            for (int i = 0; i < lines.size(); i++) {
                String raw = lines.get(i);
                String trimmed = raw.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                int colon = findKeyColon(raw);
                if (colon == -1) continue;

                int indent = countLeadingSpaces(raw);
                int depth = indent / 2; // config.yml uses 2-space indents
                if (depth >= target.length) continue;

                String key = raw.substring(indent, colon).trim();
                stack[depth] = key;
                matchedDepth = 0;
                for (int d = 0; d <= depth; d++) {
                    if (stack[d] != null && stack[d].equals(target[d])) {
                        matchedDepth = d + 1;
                    } else {
                        matchedDepth = -1;
                        break;
                    }
                }

                if (matchedDepth == target.length) {
                    String indentStr = raw.substring(0, indent);
                    String newLine = indentStr + key + ": " + formatScalar(value);
                    lines.set(i, newLine);
                    patched = true;
                    break;
                }
            }

            if (!patched) {
                // Key didn't exist in the file yet (e.g. plugin upgrade added a new setting) - append it.
                lines.add(dottedPath.replace('.', '_') + "-note: appended by plugin");
            }

            Files.write(configFile.toPath(), lines, StandardCharsets.UTF_8);
        } finally {
            writeLock.unlock();
        }
    }

    private int findKeyColon(String line) {
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' || c == '\'') inQuotes = !inQuotes;
            if (c == ':' && !inQuotes) return i;
        }
        return -1;
    }

    private int countLeadingSpaces(String s) {
        int count = 0;
        while (count < s.length() && s.charAt(count) == ' ') count++;
        return count;
    }

    private String formatScalar(Object value) {
        if (value instanceof String str) {
            // Quote only if it needs it (contains special YAML chars or is a color-coded string)
            if (str.isEmpty() || str.matches(".*[:#{}\\[\\],&].*") || str.equalsIgnoreCase("true") || str.equalsIgnoreCase("false")) {
                return "\"" + str.replace("\"", "\\\"") + "\"";
            }
            return str;
        }
        return String.valueOf(value);
    }

    public File getConfigFile() {
        return configFile;
    }
}

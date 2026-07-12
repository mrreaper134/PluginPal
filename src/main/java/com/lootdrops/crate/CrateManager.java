package com.lootdrops.crate;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.config.ConfigManager;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Handles the lifecycle of loot crates: random scheduled spawning, world placement,
 * ambient particles, expiry and persistence across restarts.
 */
public class CrateManager {

    private final LootDropsPlugin plugin;
    private final ConfigManager cfg;

    private final Map<String, ActiveCrate> activeCrates = new ConcurrentHashMap<>();

    private BukkitTask spawnTask;
    private BukkitTask ambientTask;

    private File dataFile;

    public CrateManager(LootDropsPlugin plugin) {
        this.plugin = plugin;
        this.cfg = plugin.getConfigManager();
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
    }

    // ---------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------

    public void start() {
        loadActiveCrates();
        scheduleNextSpawn();
        startAmbientTask();
    }

    public void stop() {
        if (spawnTask != null) spawnTask.cancel();
        if (ambientTask != null) ambientTask.cancel();
        saveActiveCrates();
    }

    public void restart() {
        stop();
        start();
    }

    private void scheduleNextSpawn() {
        int min = cfg.getMinIntervalSeconds();
        int max = cfg.getMaxIntervalSeconds();
        int seconds = min >= max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);
        long ticks = seconds * 20L;

        spawnTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            dropCrates();
            scheduleNextSpawn();
        }, ticks);
    }

    private void startAmbientTask() {
        ambientTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // particles
            if (cfg.isParticleEnabled()) {
                Particle particle = parseParticle(cfg.getParticleEffect());
                for (ActiveCrate ac : activeCrates.values()) {
                    Location loc = ac.getLocation();
                    if (loc.getWorld() == null) continue;
                    Location above = loc.clone().add(0.5, 1.1, 0.5);
                    loc.getWorld().spawnParticle(particle, above, 6, 0.25, 0.25, 0.25, 0.01);
                }
            }
            // expiry check
            if (cfg.getCrateLifetimeMinutes() > 0) {
                List<ActiveCrate> expired = activeCrates.values().stream()
                        .filter(ac -> ac.isExpired(cfg.getCrateLifetimeMinutes()))
                        .collect(Collectors.toList());
                for (ActiveCrate ac : expired) {
                    removeCrate(ac, false);
                }
            }
        }, 20L, 20L);
    }

    private Particle parseParticle(String name) {
        try {
            return Particle.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Particle.TOTEM;
        }
    }

    // ---------------------------------------------------------------
    // Spawning
    // ---------------------------------------------------------------

    /** Spawns a batch of crates as configured (used by the automatic timer, and force-spawn). */
    public int dropCrates() {
        if (cfg.getCrateTypes().isEmpty()) return 0;
        int min = cfg.getMinCratesPerDrop();
        int max = cfg.getMaxCratesPerDrop();
        int count = min >= max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);

        int spawned = 0;
        for (int i = 0; i < count; i++) {
            if (activeCrates.size() >= cfg.getMaxActiveCrates()) break;
            CrateType type = pickRandomCrateType();
            if (type == null) break;
            Location loc = findRandomLocation();
            if (loc == null) continue;
            spawnCrateAt(type, loc, true);
            spawned++;
        }
        return spawned;
    }

    public CrateType pickRandomCrateType() {
        Collection<CrateType> types = cfg.getCrateTypes().values();
        if (types.isEmpty()) return null;
        int totalWeight = types.stream().mapToInt(CrateType::getWeight).sum();
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (CrateType t : types) {
            cumulative += t.getWeight();
            if (roll < cumulative) return t;
        }
        return types.iterator().next();
    }

    private Location findRandomLocation() {
        List<String> worldNames = cfg.getWorlds();
        if (worldNames == null || worldNames.isEmpty()) return null;
        String worldName = worldNames.get(ThreadLocalRandom.current().nextInt(worldNames.size()));
        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;

        Location center = world.getSpawnLocation();
        int radius = cfg.getSpawnRadius();

        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
            int dz = ThreadLocalRandom.current().nextInt(-radius, radius + 1);
            int x = center.getBlockX() + dx;
            int z = center.getBlockZ() + dz;

            int y = world.getHighestBlockYAt(x, z);
            if (y <= world.getMinHeight() + 1 || y >= world.getMaxHeight() - 1) continue;

            Block ground = world.getBlockAt(x, y, z);
            Block target = world.getBlockAt(x, y + 1, z);
            if (ground.getType().isSolid() && target.getType() == Material.AIR
                    && !ground.isLiquid()) {
                String key = ActiveCrate.keyFor(new Location(world, x, y + 1, z));
                if (!activeCrates.containsKey(key)) {
                    return new Location(world, x, y + 1, z);
                }
            }
        }
        return null;
    }

    public void spawnCrateAt(CrateType type, Location loc, boolean announce) {
        Block block = loc.getBlock();
        block.setType(cfg.getCrateBlock());

        ActiveCrate ac = new ActiveCrate(UUID.randomUUID(), type.getId(), loc.getBlock().getLocation(), System.currentTimeMillis());
        activeCrates.put(ac.key(), ac);
        saveActiveCrates();

        if (announce && cfg.isBroadcastSpawn()) {
            String msg = cfg.getMessage("crate-spawned")
                    .replace("{world}", loc.getWorld().getName())
                    .replace("{x}", String.valueOf(loc.getBlockX()))
                    .replace("{y}", String.valueOf(loc.getBlockY()))
                    .replace("{z}", String.valueOf(loc.getBlockZ()));
            Bukkit.broadcastMessage(msg);
        }
    }

    // ---------------------------------------------------------------
    // Opening / removal
    // ---------------------------------------------------------------

    public ActiveCrate getCrateAt(Location loc) {
        return activeCrates.get(ActiveCrate.keyFor(loc));
    }

    public Collection<ActiveCrate> getActiveCrates() {
        return activeCrates.values();
    }

    /** Opens a crate for a player: rolls loot, gives/drops items, plays effects, removes the crate. */
    public List<org.bukkit.inventory.ItemStack> openCrate(Player player, ActiveCrate ac) {
        CrateType type = cfg.getCrateTypes().get(ac.getCrateTypeId());
        if (type == null) {
            removeCrate(ac, false);
            return Collections.emptyList();
        }

        List<org.bukkit.inventory.ItemStack> loot = type.rollLoot();
        for (org.bukkit.inventory.ItemStack stack : loot) {
            Map<Integer, org.bukkit.inventory.ItemStack> overflow = player.getInventory().addItem(stack);
            for (org.bukkit.inventory.ItemStack left : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }

        try {
            Sound sound = Sound.valueOf(cfg.getOpenSound().toUpperCase(Locale.ROOT));
            player.playSound(player.getLocation(), sound, 1f, 1f);
        } catch (IllegalArgumentException ignored) {
        }
        player.getWorld().spawnParticle(Particle.VILLAGER_HAPPY, ac.getLocation().clone().add(0.5, 1, 0.5), 20, 0.3, 0.3, 0.3, 0.05);

        if (cfg.isBroadcastOpen()) {
            String itemSummary = loot.isEmpty() ? "nothing" : loot.stream()
                    .map(i -> i.getAmount() + "x " + i.getType().name())
                    .collect(Collectors.joining(", "));
            String msg = cfg.getMessage("crate-opened")
                    .replace("{player}", player.getName())
                    .replace("{crate}", ChatColor.translateAlternateColorCodes('&', type.getDisplayName()))
                    .replace("{item}", itemSummary);
            Bukkit.broadcastMessage(msg);
        }

        removeCrate(ac, true);
        return loot;
    }

    public void removeCrate(ActiveCrate ac, boolean opened) {
        activeCrates.remove(ac.key());
        if (ac.getLocation().getWorld() != null) {
            Block b = ac.getLocation().getBlock();
            if (b.getType() == cfg.getCrateBlock()) {
                b.setType(Material.AIR);
            }
        }
        saveActiveCrates();
    }

    public void removeAll() {
        for (ActiveCrate ac : new ArrayList<>(activeCrates.values())) {
            removeCrate(ac, true);
        }
    }

    // ---------------------------------------------------------------
    // Persistence
    // ---------------------------------------------------------------

    private void saveActiveCrates() {
        YamlConfiguration yml = new YamlConfiguration();
        List<Map<String, Object>> list = new ArrayList<>();
        for (ActiveCrate ac : activeCrates.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("uuid", ac.getUniqueId().toString());
            m.put("crate", ac.getCrateTypeId());
            m.put("world", ac.getLocation().getWorld().getName());
            m.put("x", ac.getLocation().getBlockX());
            m.put("y", ac.getLocation().getBlockY());
            m.put("z", ac.getLocation().getBlockZ());
            m.put("spawned-at", ac.getSpawnedAtMillis());
            list.add(m);
        }
        yml.set("active-crates", list);
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yml.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save active crates: " + e.getMessage());
        }
    }

    private void loadActiveCrates() {
        activeCrates.clear();
        if (!dataFile.exists()) return;
        FileConfiguration yml = YamlConfiguration.loadConfiguration(dataFile);
        List<Map<?, ?>> list = yml.getMapList("active-crates");
        for (Map<?, ?> m : list) {
            try {
                String worldName = String.valueOf(m.get("world"));
                World world = Bukkit.getWorld(worldName);
                if (world == null) continue;
                int x = Integer.parseInt(String.valueOf(m.get("x")));
                int y = Integer.parseInt(String.valueOf(m.get("y")));
                int z = Integer.parseInt(String.valueOf(m.get("z")));
                String crateId = String.valueOf(m.get("crate"));
                long spawnedAt = m.get("spawned-at") != null ? Long.parseLong(String.valueOf(m.get("spawned-at"))) : System.currentTimeMillis();
                UUID uuid = m.get("uuid") != null ? UUID.fromString(String.valueOf(m.get("uuid"))) : UUID.randomUUID();

                Location loc = new Location(world, x, y, z);
                ActiveCrate ac = new ActiveCrate(uuid, crateId, loc, spawnedAt);

                // Only keep it if the block is still actually a crate block (world may have changed while offline)
                if (loc.getBlock().getType() == cfg.getCrateBlock()) {
                    activeCrates.put(ac.key(), ac);
                }
            } catch (Exception ex) {
                plugin.getLogger().warning("Skipped malformed active crate entry: " + ex.getMessage());
            }
        }
    }
}

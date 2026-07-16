package com.example.landclaim.war.gui;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Feature 3 - The Ultimate In-Game Admin Config Editor.
 *
 * Pattern used throughout: every button is built by {@link #configButton}, which takes the
 * config.yml dotted path, an icon, a display label, and either:
 *   - a fixed cycle of values (booleans / enums -> left-click cycles forward, right-click back), or
 *   - a chat-input capture (numbers / free text / block & item selection by holding an item)
 * Clicking a button always ends the same way: ConfigManager#set(path, value), which hot-saves
 * to config.yml and fires reload listeners immediately - no restart, no "/reload".
 */
public class WarEditorGUI implements Listener {

    private final ClaimPlugin plugin;
    private final ConfigManager config;

    // Pending chat-input capture: player -> (config path, parser/validator that also saves)
    private final Map<UUID, PendingInput> pendingInputs = new HashMap<>();
    // Per-inventory slot -> click action, so we don't need fragile item-name matching
    private final Map<Inventory, Map<Integer, BiConsumer<Player, Boolean>>> actions = new WeakHashMap<>();

    private record PendingInput(String path, Function<String, Object> parser, BukkitTask timeoutTask) {}

    public WarEditorGUI(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    // ------------------------------------------------------------------
    //  Main menu
    // ------------------------------------------------------------------

    public void openMain(Player admin) {
        EditorHolder holder = new EditorHolder(EditorHolder.Page.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27, legacy(config.getGuiEditorTitle()));
        holder.setInventory(inv);
        Map<Integer, BiConsumer<Player, Boolean>> slotActions = new HashMap<>();

        inv.setItem(10, icon(Material.GOLDEN_SHOVEL, "§6General Claim Settings", "§7Tool item, accrual rate, size limits"));
        slotActions.put(10, (p, left) -> openGeneralClaims(p));

        inv.setItem(12, icon(Material.GOLD_INGOT, "§6War Costs & Durations", "§7Declaration cost, timeout, prepare/active length"));
        slotActions.put(12, (p, left) -> openWarCosts(p));

        inv.setItem(14, icon(Material.IRON_SWORD, "§6War Mechanics", "§7Behavior mode, temp-trust level, rollback"));
        slotActions.put(14, (p, left) -> openWarMechanics(p));

        inv.setItem(16, icon(Material.RESPAWN_ANCHOR, "§6Victory Variables", "§7Kill targets, war core block"));
        slotActions.put(16, (p, left) -> openVictory(p));

        actions.put(inv, slotActions);
        admin.openInventory(inv);
    }

    // ------------------------------------------------------------------
    //  Page: General Claim Settings
    // ------------------------------------------------------------------

    private void openGeneralClaims(Player admin) {
        EditorHolder holder = new EditorHolder(EditorHolder.Page.GENERAL_CLAIMS);
        Inventory inv = Bukkit.createInventory(holder, 27, legacy("§8&lGeneral Claim Settings"));
        holder.setInventory(inv);
        Map<Integer, BiConsumer<Player, Boolean>> slotActions = new HashMap<>();

        // Claim tool: click while holding an item in your main hand to set it as the tool.
        Material currentTool = Material.matchMaterial(config.getClaimToolMaterial());
        inv.setItem(10, icon(currentTool != null ? currentTool : Material.GOLDEN_SHOVEL,
                "§eClaim Tool: §f" + config.getClaimToolMaterial(),
                "§7Click while holding an item", "§7to set it as the claim tool."));
        slotActions.put(10, (p, left) -> {
            ItemStack held = p.getInventory().getItemInMainHand();
            if (held == null || held.getType() == Material.AIR) {
                p.sendMessage("§cHold the item you want to use as the claim tool first.");
                return;
            }
            config.set("claims.tool-material", held.getType().name());
            p.sendMessage("§aClaim tool set to §f" + held.getType().name());
            openGeneralClaims(p); // refresh
        });

        inv.setItem(12, icon(Material.CLOCK, "§eBlocks Per Hour: §f" + config.getClaimBlocksPerHour(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(12, (p, left) -> promptNumberInput(p, "claims.blocks-per-hour",
                "Enter claim blocks earned per hour of playtime:", 0, Integer.MAX_VALUE, this::openGeneralClaims));

        inv.setItem(13, icon(Material.EMERALD, "§eStarting Blocks: §f" + config.getStartingClaimBlocks(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(13, (p, left) -> promptNumberInput(p, "claims.starting-blocks",
                "Enter starting claim blocks for new players:", 0, Integer.MAX_VALUE, this::openGeneralClaims));

        inv.setItem(14, icon(Material.MAP, "§eMin Claim Size: §f" + config.getMinClaimSize(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(14, (p, left) -> promptNumberInput(p, "claims.min-claim-size",
                "Enter the minimum claim area (blocks^2):", 1, Integer.MAX_VALUE, this::openGeneralClaims));

        inv.setItem(15, icon(Material.FILLED_MAP, "§eMax Claim Size: §f" + config.getMaxClaimSize(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(15, (p, left) -> promptNumberInput(p, "claims.max-claim-size",
                "Enter the maximum claim area (blocks^2):", 1, Integer.MAX_VALUE, this::openGeneralClaims));

        inv.setItem(22, backButton());
        slotActions.put(22, (p, left) -> openMain(p));

        actions.put(inv, slotActions);
        admin.openInventory(inv);
    }

    // ------------------------------------------------------------------
    //  Page: War Costs & Durations
    // ------------------------------------------------------------------

    private void openWarCosts(Player admin) {
        EditorHolder holder = new EditorHolder(EditorHolder.Page.WAR_COSTS);
        Inventory inv = Bukkit.createInventory(holder, 27, legacy("§8&lWar Costs & Durations"));
        holder.setInventory(inv);
        Map<Integer, BiConsumer<Player, Boolean>> slotActions = new HashMap<>();

        inv.setItem(10, icon(Material.SUNFLOWER, "§eDeclaration Cost (Vault): §f" + config.getWarDeclarationCostCurrency(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(10, (p, left) -> promptDecimalInput(p, "war.declaration-cost-currency",
                "Enter the Vault currency cost to declare war (0 = disabled):", 0, Double.MAX_VALUE, this::openWarCosts));

        inv.setItem(11, icon(Material.NETHERITE_BLOCK, "§eDeclaration Cost (Claim Blocks): §f" + config.getWarDeclarationCostClaimBlocks(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(11, (p, left) -> promptNumberInput(p, "war.declaration-cost-claimblocks",
                "Enter the claim-block cost to declare war (0 = disabled):", 0, Integer.MAX_VALUE, this::openWarCosts));

        inv.setItem(13, icon(Material.CLOCK, "§eConsent Timeout: §f" + config.getWarConsentTimeoutSeconds() + "s",
                "§7Left-click: type a new value (seconds)"));
        slotActions.put(13, (p, left) -> promptNumberInput(p, "war.consent-timeout-seconds",
                "Enter seconds before an unanswered war challenge auto-declines:", 5, 3600, this::openWarCosts));

        inv.setItem(15, icon(Material.ORANGE_DYE, "§ePrepare Duration: §f" + config.getWarPrepareDurationMinutes() + "m",
                "§7Left-click: type a new value (minutes)"));
        slotActions.put(15, (p, left) -> promptNumberInput(p, "war.prepare-duration-minutes",
                "Enter the warmup/prepare phase length in minutes:", 0, 10080, this::openWarCosts));

        inv.setItem(16, icon(Material.RED_DYE, "§eActive Duration: §f" + config.getWarActiveDurationMinutes() + "m",
                "§7Left-click: type a new value (minutes)"));
        slotActions.put(16, (p, left) -> promptNumberInput(p, "war.active-duration-minutes",
                "Enter the active combat phase length in minutes:", 1, 10080, this::openWarCosts));

        inv.setItem(19, toggleIcon("Show Actionbar Countdown", config.getWarShowActionbarCountdown()));
        slotActions.put(19, (p, left) -> {
            boolean newVal = !config.getWarShowActionbarCountdown();
            config.set("war.show-actionbar-countdown", newVal);
            openWarCosts(p);
        });

        inv.setItem(20, toggleIcon("Announce Countdown On Login", config.getWarAnnounceCountdownOnLogin()));
        slotActions.put(20, (p, left) -> {
            boolean newVal = !config.getWarAnnounceCountdownOnLogin();
            config.set("war.announce-countdown-on-login", newVal);
            openWarCosts(p);
        });

        inv.setItem(22, backButton());
        slotActions.put(22, (p, left) -> openMain(p));

        actions.put(inv, slotActions);
        admin.openInventory(inv);
    }

    // ------------------------------------------------------------------
    //  Page: War Mechanics
    // ------------------------------------------------------------------

    private void openWarMechanics(Player admin) {
        EditorHolder holder = new EditorHolder(EditorHolder.Page.WAR_MECHANICS);
        Inventory inv = Bukkit.createInventory(holder, 27, legacy("§8&lWar Mechanics"));
        holder.setInventory(inv);
        Map<Integer, BiConsumer<Player, Boolean>> slotActions = new HashMap<>();

        String mode = config.getWarBehaviorMode();
        inv.setItem(11, icon(mode.equals("DISABLE_PROTECTION") ? Material.BARRIER : Material.SHIELD,
                "§eBehavior Mode: §f" + mode,
                "§7Click to toggle:", "§7DISABLE_PROTECTION <-> TEMPORARY_TRUST"));
        slotActions.put(11, (p, left) -> {
            String next = mode.equals("DISABLE_PROTECTION") ? "TEMPORARY_TRUST" : "DISABLE_PROTECTION";
            config.set("war.behavior-mode", next);
            openWarMechanics(p);
        });

        String trustLevel = config.getWarTempTrustLevel();
        List<String> levels = List.of("NONE", "ACCESS", "CONTAINER", "BUILD");
        inv.setItem(13, icon(Material.TRIPWIRE_HOOK, "§eAttacker Trust Level: §f" + trustLevel,
                "§7Only used under TEMPORARY_TRUST.",
                "§7Left-click: next  §7Right-click: previous"));
        slotActions.put(13, (p, left) -> {
            int idx = levels.indexOf(trustLevel);
            int next = left ? (idx + 1) % levels.size() : (idx - 1 + levels.size()) % levels.size();
            config.set("war.temp-trust-level", levels.get(next));
            openWarMechanics(p);
        });

        inv.setItem(15, toggleIcon("Rollback Blocks On War End", config.getWarRollbackOnEnd()));
        slotActions.put(15, (p, left) -> {
            config.set("war.rollback-blocks-on-end", !config.getWarRollbackOnEnd());
            openWarMechanics(p);
        });

        inv.setItem(22, backButton());
        slotActions.put(22, (p, left) -> openMain(p));

        actions.put(inv, slotActions);
        admin.openInventory(inv);
    }

    // ------------------------------------------------------------------
    //  Page: Victory Variables
    // ------------------------------------------------------------------

    private void openVictory(Player admin) {
        EditorHolder holder = new EditorHolder(EditorHolder.Page.VICTORY);
        Inventory inv = Bukkit.createInventory(holder, 27, legacy("§8&lVictory Variables"));
        holder.setInventory(inv);
        Map<Integer, BiConsumer<Player, Boolean>> slotActions = new HashMap<>();

        inv.setItem(10, icon(Material.IRON_SWORD, "§eAttacker Kills Required: §f" + config.getAttackerKillsRequired(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(10, (p, left) -> promptNumberInput(p, "war.victory.attacker-kills-required",
                "Enter total defender kills needed for attackers to win:", 1, 10000, this::openVictory));

        inv.setItem(12, icon(Material.SHIELD, "§eDefender Kills Required: §f" + config.getDefenderKillsRequired(),
                "§7Left-click: type a new value in chat"));
        slotActions.put(12, (p, left) -> promptNumberInput(p, "war.victory.defender-kills-required",
                "Enter total attacker kills needed for defenders to win early:", 1, 10000, this::openVictory));

        // War Core block: click while holding a block item to set the core block type
        Material core = Material.matchMaterial(config.getWarCoreBlock());
        inv.setItem(14, icon(core != null ? core : Material.RESPAWN_ANCHOR,
                "§eWar Core Block: §f" + config.getWarCoreBlock(),
                "§7Click while holding a block", "§7to set it as the war core."));
        slotActions.put(14, (p, left) -> {
            ItemStack held = p.getInventory().getItemInMainHand();
            if (held == null || !held.getType().isBlock()) {
                p.sendMessage("§cHold a block item to set it as the war core.");
                return;
            }
            config.set("war.victory.war-core-block", held.getType().name());
            p.sendMessage("§aWar core block set to §f" + held.getType().name());
            openVictory(p);
        });

        inv.setItem(16, toggleIcon("Defenders Win On Timeout", config.getDefenderWinsOnTimeout()));
        slotActions.put(16, (p, left) -> {
            config.set("war.victory.defender-wins-on-timeout", !config.getDefenderWinsOnTimeout());
            openVictory(p);
        });

        inv.setItem(22, backButton());
        slotActions.put(22, (p, left) -> openMain(p));

        actions.put(inv, slotActions);
        admin.openInventory(inv);
    }

    // ------------------------------------------------------------------
    //  Click routing
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof EditorHolder)) return;
        event.setCancelled(true); // never let admins pull items out of the editor

        Map<Integer, BiConsumer<Player, Boolean>> slotActions = actions.get(event.getInventory());
        if (slotActions == null) return;
        BiConsumer<Player, Boolean> action = slotActions.get(event.getRawSlot());
        if (action == null) return;
        if (!(event.getWhoClicked() instanceof Player admin)) return;

        boolean isLeftClick = event.isLeftClick();
        action.accept(admin, isLeftClick);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        // Free the action map for this specific inventory instance promptly (WeakHashMap also
        // handles this eventually, but explicit cleanup avoids holding onto closed inventories
        // during long GUI sessions with many page navigations).
        actions.remove(event.getInventory());
    }

    // ------------------------------------------------------------------
    //  Chat-input capture (used for numeric / free text entry, e.g. Anvil-style input
    //  without needing an actual Anvil GUI - simpler and works for arbitrarily long values)
    // ------------------------------------------------------------------

    private void promptNumberInput(Player admin, String path, String prompt, int min, int max, java.util.function.Consumer<Player> reopen) {
        admin.closeInventory();
        admin.sendMessage("§e" + prompt + " §7(type a number in chat, or 'cancel')");
        Function<String, Object> parser = raw -> {
            int val;
            try {
                val = Integer.parseInt(raw.trim());
            } catch (NumberFormatException ex) {
                admin.sendMessage("§cNot a valid whole number. Try again or type 'cancel'.");
                return null;
            }
            if (val < min || val > max) {
                admin.sendMessage("§cValue must be between " + min + " and " + max + ".");
                return null;
            }
            return val;
        };
        beginCapture(admin, path, parser, reopen);
    }

    private void promptDecimalInput(Player admin, String path, String prompt, double min, double max, java.util.function.Consumer<Player> reopen) {
        admin.closeInventory();
        admin.sendMessage("§e" + prompt + " §7(type a number in chat, or 'cancel')");
        Function<String, Object> parser = raw -> {
            double val;
            try {
                val = Double.parseDouble(raw.trim());
            } catch (NumberFormatException ex) {
                admin.sendMessage("§cNot a valid number. Try again or type 'cancel'.");
                return null;
            }
            if (val < min || val > max) {
                admin.sendMessage("§cValue must be between " + min + " and " + max + ".");
                return null;
            }
            return val;
        };
        beginCapture(admin, path, parser, reopen);
    }

    private void beginCapture(Player admin, String path, Function<String, Object> parser, java.util.function.Consumer<Player> reopen) {
        // 30-second capture window; if it expires we just drop the capture silently.
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            PendingInput p = pendingInputs.remove(admin.getUniqueId());
            if (p != null) admin.sendMessage("§cInput timed out.");
        }, 20L * 30);
        pendingInputs.put(admin.getUniqueId(), new PendingInput(path, raw -> {
            Object result = parser.apply(raw);
            if (result != null) {
                config.set(path, result);
                admin.sendMessage("§aSaved §f" + path + " §a= §f" + result);
                Bukkit.getScheduler().runTask(plugin, () -> reopen.accept(admin));
            }
            return result;
        }, timeout));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChatCapture(AsyncChatEvent event) {
        Player admin = event.getPlayer();
        PendingInput pending = pendingInputs.get(admin.getUniqueId());
        if (pending == null) return;

        event.setCancelled(true); // don't broadcast admin's raw config input to public chat
        String raw = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (raw.equalsIgnoreCase("cancel")) {
                pending.timeoutTask().cancel();
                pendingInputs.remove(admin.getUniqueId());
                admin.sendMessage("§7Cancelled.");
                return;
            }
            Object result = pending.parser().apply(raw);
            if (result != null) {
                pending.timeoutTask().cancel();
                pendingInputs.remove(admin.getUniqueId());
            }
            // if result == null, parser already told the player what was wrong; capture stays open
        });
    }

    // ------------------------------------------------------------------
    //  Item builders
    // ------------------------------------------------------------------

    private ItemStack icon(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        List<Component> loreComponents = new ArrayList<>();
        for (String line : lore) loreComponents.add(Component.text(line));
        meta.lore(loreComponents);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack toggleIcon(String label, boolean value) {
        return icon(value ? Material.LIME_DYE : Material.GRAY_DYE,
                (value ? "§a" : "§7") + label + ": " + (value ? "§aENABLED" : "§cDISABLED"),
                "§7Click to toggle");
    }

    private ItemStack backButton() {
        return icon(Material.ARROW, "§7« Back to main menu");
    }

    private String legacy(String withAmpersands) {
        return ChatColor.translateAlternateColorCodes('&', withAmpersands);
    }
}

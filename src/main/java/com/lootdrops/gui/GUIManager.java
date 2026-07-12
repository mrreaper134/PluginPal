package com.lootdrops.gui;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.config.ConfigManager;
import com.lootdrops.crate.ActiveCrate;
import com.lootdrops.crate.CrateManager;
import com.lootdrops.crate.CrateType;
import com.lootdrops.crate.LootItem;
import com.lootdrops.gui.GUIHolders.*;
import com.lootdrops.util.InputManager;
import com.lootdrops.util.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class GUIManager implements Listener {

    private final LootDropsPlugin plugin;
    private final InputManager inputManager = new InputManager();

    private static final int PAGE_SIZE = 45; // slots 0-44 of a 54 slot inventory

    public GUIManager(LootDropsPlugin plugin) {
        this.plugin = plugin;
    }

    public InputManager getInputManager() {
        return inputManager;
    }

    private ConfigManager cfg() {
        return plugin.getConfigManager();
    }

    private CrateManager crates() {
        return plugin.getCrateManager();
    }

    // =========================================================
    // Builders
    // =========================================================

    public void openMainMenu(Player player) {
        MainMenuHolder holder = new MainMenuHolder();
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 27, ChatColor.GOLD + "" + ChatColor.BOLD + "LootDrops");
        holder.setInventory(inv);

        fillBorder(inv);
        inv.setItem(10, new ItemBuilder(Material.CHEST).name("&6Crate Types").lore("&7View, create and edit", "&7crate types & their loot.", "", "&eClick to open").build());
        inv.setItem(12, new ItemBuilder(Material.COMPASS).name("&6Active Crates").lore("&7See crates currently", "&7placed in the world.", "", "&eClick to open").build());
        inv.setItem(14, new ItemBuilder(Material.REDSTONE).name("&6Settings").lore("&7Timing, radius, broadcasts", "&7and other global options.", "", "&eClick to open").build());
        inv.setItem(16, new ItemBuilder(Material.NETHER_STAR).name("&6Force Drop Now").lore("&7Immediately spawn a batch", "&7of crates in the world.", "", "&eClick to run").build());
        inv.setItem(22, new ItemBuilder(Material.BOOK).name("&6Reload Config").lore("&7Reload config.yml from disk.", "", "&eClick to reload").build());
        inv.setItem(26, new ItemBuilder(Material.BARRIER).name("&cClose").build());

        player.openInventory(inv);
    }

    public void openCrateList(Player player, int page) {
        CrateListHolder holder = new CrateListHolder();
        holder.page = page;
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 54, ChatColor.GOLD + "Crate Types " + ChatColor.GRAY + "(page " + (page + 1) + ")");
        holder.setInventory(inv);

        List<CrateType> types = new ArrayList<>(cfg().getCrateTypes().values());
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < types.size(); i++) {
            CrateType t = types.get(start + i);
            inv.setItem(i, new ItemBuilder(t.getIcon())
                    .name(t.getDisplayName())
                    .lore("&7Weight: &f" + t.getWeight(),
                            "&7Items: &f" + t.getMinItems() + "-" + t.getMaxItems(),
                            "&7Loot entries: &f" + t.getLoot().size(),
                            "&7Key required: &f" + t.isKeyRequired(),
                            "",
                            "&eClick to edit")
                    .build());
        }

        inv.setItem(45, navItem("&ePrevious Page", page > 0));
        inv.setItem(47, new ItemBuilder(Material.EMERALD).name("&aCreate New Crate").lore("&7Click and type an ID", "&7for the new crate type.").build());
        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Back to Main Menu").build());
        inv.setItem(53, navItem("&eNext Page", start + PAGE_SIZE < types.size()));

        player.openInventory(inv);
    }

    public void openCrateEditor(Player player, String crateId) {
        CrateType t = cfg().getCrateTypes().get(crateId);
        if (t == null) {
            player.sendMessage(cfg().getMessage("crate-not-found").replace("{id}", crateId));
            return;
        }
        CrateEditorHolder holder = new CrateEditorHolder(crateId);
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 36, ChatColor.GOLD + "Edit Crate: " + ChatColor.RESET + t.getId());
        holder.setInventory(inv);
        fillBorder(inv);

        inv.setItem(10, new ItemBuilder(Material.NAME_TAG).name("&6Display Name").lore("&7Current: " + t.getDisplayName(), "", "&eClick to rename").build());
        inv.setItem(11, new ItemBuilder(t.getIcon()).name("&6Icon").lore("&7Current: &f" + t.getIcon().name(), "", "&eClick to change (chat)").build());
        inv.setItem(12, new ItemBuilder(Material.PAPER).name("&6Spawn Weight").lore("&7Current: &f" + t.getWeight(), "", "&eLeft-click: +1  Right-click: -1", "&eShift: +/-10").build());
        inv.setItem(13, new ItemBuilder(Material.HOPPER).name("&6Min Items").lore("&7Current: &f" + t.getMinItems(), "", "&eLeft-click: +1  Right-click: -1").build());
        inv.setItem(14, new ItemBuilder(Material.HOPPER).name("&6Max Items").lore("&7Current: &f" + t.getMaxItems(), "", "&eLeft-click: +1  Right-click: -1").build());
        inv.setItem(15, new ItemBuilder(t.isKeyRequired() ? Material.TRIPWIRE_HOOK : Material.BARRIER)
                .name("&6Key Required: " + (t.isKeyRequired() ? "&aYes" : "&cNo"))
                .lore("&7Players need a key item", "&7to open this crate.", "", "&eClick to toggle").build());
        inv.setItem(16, new ItemBuilder(t.getKeyMaterial()).name("&6Key Item").lore("&7Current: &f" + t.getKeyMaterial().name(), "", "&eClick to change (chat)").build());

        inv.setItem(20, new ItemBuilder(Material.CHEST_MINECART).name("&6Loot Table").lore("&7" + t.getLoot().size() + " loot entries", "", "&eClick to edit").build());
        inv.setItem(24, new ItemBuilder(Material.BARRIER).name("&cDelete This Crate").lore("&7This cannot be undone.", "", "&eClick and type CONFIRM").build());

        inv.setItem(31, new ItemBuilder(Material.ARROW).name("&7Back to Crate List").build());

        player.openInventory(inv);
    }

    public void openLootList(Player player, String crateId, int page) {
        CrateType t = cfg().getCrateTypes().get(crateId);
        if (t == null) return;
        LootListHolder holder = new LootListHolder(crateId);
        holder.page = page;
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 54, ChatColor.GOLD + "Loot: " + ChatColor.RESET + t.getId() + ChatColor.GRAY + " (page " + (page + 1) + ")");
        holder.setInventory(inv);

        List<LootItem> loot = t.getLoot();
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < loot.size(); i++) {
            LootItem li = loot.get(start + i);
            inv.setItem(i, new ItemBuilder(li.getMaterial())
                    .name(li.getDisplayName() != null ? li.getDisplayName() : "&f" + li.getMaterial().name())
                    .lore("&7Amount: &f" + li.getMinAmount() + "-" + li.getMaxAmount(),
                            "&7Weight: &f" + li.getWeight(),
                            "",
                            "&eClick to edit  &cShift-click to delete")
                    .build());
        }

        inv.setItem(45, navItem("&ePrevious Page", page > 0));
        inv.setItem(47, new ItemBuilder(Material.EMERALD).name("&aAdd Loot Item").lore("&7Click and type a material", "&7name (e.g. DIAMOND).").build());
        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Back to Crate Editor").build());
        inv.setItem(53, navItem("&eNext Page", start + PAGE_SIZE < loot.size()));

        player.openInventory(inv);
    }

    public void openLootItemEditor(Player player, String crateId, int index) {
        CrateType t = cfg().getCrateTypes().get(crateId);
        if (t == null || index < 0 || index >= t.getLoot().size()) return;
        LootItem li = t.getLoot().get(index);

        LootItemHolder holder = new LootItemHolder(crateId, index);
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 36, ChatColor.GOLD + "Edit Loot Item");
        holder.setInventory(inv);
        fillBorder(inv);

        inv.setItem(10, new ItemBuilder(li.getMaterial()).name("&6Material").lore("&7Current: &f" + li.getMaterial().name(), "", "&eClick to change (chat)").build());
        inv.setItem(12, new ItemBuilder(Material.HOPPER).name("&6Min Amount").lore("&7Current: &f" + li.getMinAmount(), "", "&eLeft: +1  Right: -1").build());
        inv.setItem(13, new ItemBuilder(Material.HOPPER).name("&6Max Amount").lore("&7Current: &f" + li.getMaxAmount(), "", "&eLeft: +1  Right: -1").build());
        inv.setItem(14, new ItemBuilder(Material.PAPER).name("&6Weight").lore("&7Current: &f" + li.getWeight(), "", "&eLeft: +1  Right: -1  Shift: +/-10").build());
        inv.setItem(15, new ItemBuilder(Material.NAME_TAG).name("&6Display Name").lore("&7Current: " + (li.getDisplayName() != null ? li.getDisplayName() : "&fnone"), "", "&eClick to set (type 'clear' to remove)").build());

        inv.setItem(20, new ItemBuilder(Material.BARRIER).name("&cDelete This Item").lore("&eClick to remove from loot table").build());
        inv.setItem(31, new ItemBuilder(Material.ARROW).name("&7Back to Loot Table").build());

        player.openInventory(inv);
    }

    public void openSettings(Player player) {
        SettingsHolder holder = new SettingsHolder();
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 45, ChatColor.GOLD + "" + ChatColor.BOLD + "LootDrops Settings");
        holder.setInventory(inv);
        fillBorder(inv);

        ConfigManager c = cfg();
        inv.setItem(10, new ItemBuilder(Material.CLOCK).name("&6Min Interval (s)").lore("&7Current: &f" + c.getMinIntervalSeconds(), "", "&eLeft:+30 Right:-30 Shift:+/-300", "&eQ: set exact").build());
        inv.setItem(11, new ItemBuilder(Material.CLOCK).name("&6Max Interval (s)").lore("&7Current: &f" + c.getMaxIntervalSeconds(), "", "&eLeft:+30 Right:-30 Shift:+/-300", "&eQ: set exact").build());
        inv.setItem(12, new ItemBuilder(Material.HOPPER).name("&6Min Crates / Drop").lore("&7Current: &f" + c.getMinCratesPerDrop(), "", "&eLeft:+1 Right:-1").build());
        inv.setItem(13, new ItemBuilder(Material.HOPPER).name("&6Max Crates / Drop").lore("&7Current: &f" + c.getMaxCratesPerDrop(), "", "&eLeft:+1 Right:-1").build());
        inv.setItem(14, new ItemBuilder(Material.CHEST).name("&6Max Active Crates").lore("&7Current: &f" + c.getMaxActiveCrates(), "", "&eLeft:+1 Right:-1 Shift:+/-5").build());
        inv.setItem(15, new ItemBuilder(Material.CLOCK).name("&6Crate Lifetime (min)").lore("&7Current: &f" + c.getCrateLifetimeMinutes() + " &7(0 = never expires)", "", "&eLeft:+5 Right:-5").build());
        inv.setItem(16, new ItemBuilder(Material.MAP).name("&6Spawn Radius").lore("&7Current: &f" + c.getSpawnRadius(), "", "&eLeft:+50 Right:-50 Shift:+/-250").build());

        inv.setItem(19, new ItemBuilder(c.getCrateBlock()).name("&6Crate Block").lore("&7Current: &f" + c.getCrateBlock().name(), "", "&eClick to change (chat)").build());
        inv.setItem(20, new ItemBuilder(c.isParticleEnabled() ? Material.FIREWORK_STAR : Material.GUNPOWDER)
                .name("&6Particles: " + (c.isParticleEnabled() ? "&aOn" : "&cOff"))
                .lore("&eClick to toggle").build());
        inv.setItem(21, new ItemBuilder(Material.NAME_TAG).name("&6Particle Effect").lore("&7Current: &f" + c.getParticleEffect(), "", "&eClick to change (chat)").build());
        inv.setItem(22, new ItemBuilder(Material.NOTE_BLOCK).name("&6Open Sound").lore("&7Current: &f" + c.getOpenSound(), "", "&eClick to change (chat)").build());
        inv.setItem(23, new ItemBuilder(c.isBroadcastSpawn() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("&6Broadcast Spawns: " + (c.isBroadcastSpawn() ? "&aOn" : "&cOff"))
                .lore("&eClick to toggle").build());
        inv.setItem(24, new ItemBuilder(c.isBroadcastOpen() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("&6Broadcast Opens: " + (c.isBroadcastOpen() ? "&aOn" : "&cOff"))
                .lore("&eClick to toggle").build());

        inv.setItem(28, new ItemBuilder(Material.BOOK).name("&6Enabled Worlds").lore(java.util.stream.Stream.concat(worldLore(c).stream(), java.util.stream.Stream.of("", "&eClick to add/remove (chat)")).toList()).build());

        inv.setItem(40, new ItemBuilder(Material.ARROW).name("&7Back to Main Menu").build());

        player.openInventory(inv);
    }

    private List<String> worldLore(ConfigManager c) {
        List<String> lore = new ArrayList<>();
        lore.add("&7Current:");
        if (c.getWorlds() == null || c.getWorlds().isEmpty()) {
            lore.add("&c(none)");
        } else {
            for (String w : c.getWorlds()) lore.add("&f - " + w);
        }
        return lore;
    }

    public void openActiveCrates(Player player, int page) {
        ActiveCratesHolder holder = new ActiveCratesHolder();
        holder.page = page;
        Inventory inv = org.bukkit.Bukkit.createInventory(holder, 54, ChatColor.GOLD + "Active Crates " + ChatColor.GRAY + "(page " + (page + 1) + ")");
        holder.setInventory(inv);

        List<ActiveCrate> list = new ArrayList<>(crates().getActiveCrates());
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < list.size(); i++) {
            ActiveCrate ac = list.get(start + i);
            CrateType t = cfg().getCrateTypes().get(ac.getCrateTypeId());
            Material icon = t != null ? t.getIcon() : Material.CHEST;
            String name = t != null ? t.getDisplayName() : ac.getCrateTypeId();
            inv.setItem(i, new ItemBuilder(icon)
                    .name(name)
                    .lore("&7World: &f" + ac.getLocation().getWorld().getName(),
                            "&7X: &f" + ac.getLocation().getBlockX() + " &7Y: &f" + ac.getLocation().getBlockY() + " &7Z: &f" + ac.getLocation().getBlockZ(),
                            "",
                            "&eShift-click to remove")
                    .build());
        }

        if (list.isEmpty()) {
            inv.setItem(22, new ItemBuilder(Material.BARRIER).name("&7No active crates").build());
        }

        inv.setItem(45, navItem("&ePrevious Page", page > 0));
        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Back to Main Menu").build());
        inv.setItem(53, navItem("&eNext Page", start + PAGE_SIZE < list.size()));

        player.openInventory(inv);
    }

    // =========================================================
    // Click handling
    // =========================================================

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof BaseHolder)) return;
        // block interaction with the player's own inventory while a LootDrops GUI is open
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            event.setCancelled(true);
            return;
        }
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        Object holder = event.getInventory().getHolder();
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        if (holder instanceof MainMenuHolder) {
            handleMainMenu(player, event.getSlot());
        } else if (holder instanceof CrateListHolder h) {
            handleCrateList(player, event, h);
        } else if (holder instanceof CrateEditorHolder h) {
            handleCrateEditor(player, event, h);
        } else if (holder instanceof LootListHolder h) {
            handleLootList(player, event, h);
        } else if (holder instanceof LootItemHolder h) {
            handleLootItemEditor(player, event, h);
        } else if (holder instanceof SettingsHolder) {
            handleSettings(player, event);
        } else if (holder instanceof ActiveCratesHolder h) {
            handleActiveCrates(player, event, h);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof BaseHolder) {
            event.setCancelled(true);
        }
    }

    private void handleMainMenu(Player player, int slot) {
        switch (slot) {
            case 10 -> openCrateList(player, 0);
            case 12 -> openActiveCrates(player, 0);
            case 14 -> openSettings(player);
            case 16 -> {
                int spawned = crates().dropCrates();
                player.sendMessage(cfg().getMessage("forced-spawn").replace("{count}", String.valueOf(spawned)));
                openMainMenu(player);
            }
            case 22 -> {
                plugin.reload();
                player.sendMessage(cfg().getMessage("reload-success"));
                openMainMenu(player);
            }
            case 26 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void handleCrateList(Player player, InventoryClickEvent event, CrateListHolder h) {
        int slot = event.getSlot();
        List<CrateType> types = new ArrayList<>(cfg().getCrateTypes().values());
        if (slot < PAGE_SIZE) {
            int index = h.page * PAGE_SIZE + slot;
            if (index < types.size()) {
                openCrateEditor(player, types.get(index).getId());
            }
            return;
        }
        switch (slot) {
            case 45 -> {
                if (h.page > 0) openCrateList(player, h.page - 1);
            }
            case 47 -> inputManager.request(player, "Type an ID for the new crate type (letters/numbers, no spaces):", input -> {
                String id = input.trim().toLowerCase().replaceAll("[^a-z0-9_-]", "");
                if (id.isEmpty()) {
                    player.sendMessage(ChatColor.RED + "Invalid ID.");
                    return;
                }
                if (cfg().getCrateTypes().containsKey(id)) {
                    player.sendMessage(ChatColor.RED + "A crate with that ID already exists.");
                    return;
                }
                CrateType t = new CrateType(id, "&f" + id, Material.CHEST, 10, false, Material.TRIPWIRE_HOOK, 1, 3);
                cfg().getCrateTypes().put(id, t);
                cfg().save();
                player.sendMessage(ChatColor.GREEN + "Created crate '" + id + "'.");
                openCrateEditor(player, id);
            });
            case 49 -> openMainMenu(player);
            case 53 -> {
                if ((h.page + 1) * PAGE_SIZE < types.size()) openCrateList(player, h.page + 1);
            }
            default -> {
            }
        }
    }

    private void handleCrateEditor(Player player, InventoryClickEvent event, CrateEditorHolder h) {
        CrateType t = cfg().getCrateTypes().get(h.crateId);
        if (t == null) {
            openCrateList(player, 0);
            return;
        }
        int slot = event.getSlot();
        boolean shift = event.isShiftClick();
        boolean right = event.isRightClick();

        switch (slot) {
            case 10 -> inputManager.request(player, "Type the new display name for '" + t.getId() + "' (color codes with &):", input -> {
                t.setDisplayName(input);
                cfg().save();
                openCrateEditor(player, h.crateId);
            });
            case 11 -> inputManager.request(player, "Type a material name for the icon (e.g. CHEST):", input -> {
                Material m = Material.matchMaterial(input.trim().toUpperCase());
                if (m == null) {
                    player.sendMessage(ChatColor.RED + "Unknown material.");
                    return;
                }
                t.setIcon(m);
                cfg().save();
                openCrateEditor(player, h.crateId);
            });
            case 12 -> {
                int delta = shift ? (right ? -10 : 10) : (right ? -1 : 1);
                t.setWeight(t.getWeight() + delta);
                cfg().save();
                openCrateEditor(player, h.crateId);
            }
            case 13 -> {
                t.setMinItems(t.getMinItems() + (right ? -1 : 1));
                cfg().save();
                openCrateEditor(player, h.crateId);
            }
            case 14 -> {
                t.setMaxItems(t.getMaxItems() + (right ? -1 : 1));
                cfg().save();
                openCrateEditor(player, h.crateId);
            }
            case 15 -> {
                t.setKeyRequired(!t.isKeyRequired());
                cfg().save();
                openCrateEditor(player, h.crateId);
            }
            case 16 -> inputManager.request(player, "Type a material name for the key item (e.g. TRIPWIRE_HOOK):", input -> {
                Material m = Material.matchMaterial(input.trim().toUpperCase());
                if (m == null) {
                    player.sendMessage(ChatColor.RED + "Unknown material.");
                    return;
                }
                t.setKeyMaterial(m);
                cfg().save();
                openCrateEditor(player, h.crateId);
            });
            case 20 -> openLootList(player, h.crateId, 0);
            case 24 -> inputManager.request(player, "Type CONFIRM to permanently delete crate '" + t.getId() + "':", input -> {
                if (input.equalsIgnoreCase("CONFIRM")) {
                    cfg().getCrateTypes().remove(h.crateId);
                    cfg().save();
                    player.sendMessage(ChatColor.GREEN + "Deleted crate '" + h.crateId + "'.");
                    openCrateList(player, 0);
                } else {
                    player.sendMessage(ChatColor.YELLOW + "Deletion cancelled.");
                    openCrateEditor(player, h.crateId);
                }
            });
            case 31 -> openCrateList(player, 0);
            default -> {
            }
        }
    }

    private void handleLootList(Player player, InventoryClickEvent event, LootListHolder h) {
        CrateType t = cfg().getCrateTypes().get(h.crateId);
        if (t == null) {
            openCrateList(player, 0);
            return;
        }
        int slot = event.getSlot();
        if (slot < PAGE_SIZE) {
            int index = h.page * PAGE_SIZE + slot;
            if (index < t.getLoot().size()) {
                if (event.isShiftClick()) {
                    t.removeLoot(index);
                    cfg().save();
                    openLootList(player, h.crateId, h.page);
                } else {
                    openLootItemEditor(player, h.crateId, index);
                }
            }
            return;
        }
        switch (slot) {
            case 45 -> {
                if (h.page > 0) openLootList(player, h.crateId, h.page - 1);
            }
            case 47 -> inputManager.request(player, "Type a material name to add (e.g. DIAMOND):", input -> {
                Material m = Material.matchMaterial(input.trim().toUpperCase());
                if (m == null) {
                    player.sendMessage(ChatColor.RED + "Unknown material.");
                    return;
                }
                t.addLoot(new LootItem(m, 1, 1, 10, null, null));
                cfg().save();
                player.sendMessage(ChatColor.GREEN + "Added " + m.name() + " to the loot table.");
                openLootList(player, h.crateId, h.page);
            });
            case 49 -> openCrateEditor(player, h.crateId);
            case 53 -> {
                if ((h.page + 1) * PAGE_SIZE < t.getLoot().size()) openLootList(player, h.crateId, h.page + 1);
            }
            default -> {
            }
        }
    }

    private void handleLootItemEditor(Player player, InventoryClickEvent event, LootItemHolder h) {
        CrateType t = cfg().getCrateTypes().get(h.crateId);
        if (t == null || h.index >= t.getLoot().size()) {
            openCrateList(player, 0);
            return;
        }
        LootItem li = t.getLoot().get(h.index);
        int slot = event.getSlot();
        boolean right = event.isRightClick();

        switch (slot) {
            case 10 -> inputManager.request(player, "Type a material name (e.g. DIAMOND):", input -> {
                Material m = Material.matchMaterial(input.trim().toUpperCase());
                if (m == null) {
                    player.sendMessage(ChatColor.RED + "Unknown material.");
                    return;
                }
                li.setMaterial(m);
                cfg().save();
                openLootItemEditor(player, h.crateId, h.index);
            });
            case 12 -> {
                li.setMinAmount(li.getMinAmount() + (right ? -1 : 1));
                cfg().save();
                openLootItemEditor(player, h.crateId, h.index);
            }
            case 13 -> {
                li.setMaxAmount(li.getMaxAmount() + (right ? -1 : 1));
                cfg().save();
                openLootItemEditor(player, h.crateId, h.index);
            }
            case 14 -> {
                int delta = event.isShiftClick() ? (right ? -10 : 10) : (right ? -1 : 1);
                li.setWeight(li.getWeight() + delta);
                cfg().save();
                openLootItemEditor(player, h.crateId, h.index);
            }
            case 15 -> inputManager.request(player, "Type a display name (use & for colors, or type 'clear' to remove):", input -> {
                li.setDisplayName(input.equalsIgnoreCase("clear") ? null : input);
                cfg().save();
                openLootItemEditor(player, h.crateId, h.index);
            });
            case 20 -> {
                t.removeLoot(h.index);
                cfg().save();
                player.sendMessage(ChatColor.GREEN + "Removed loot item.");
                openLootList(player, h.crateId, 0);
            }
            case 31 -> openLootList(player, h.crateId, 0);
            default -> {
            }
        }
    }

    private void handleSettings(Player player, InventoryClickEvent event) {
        ConfigManager c = cfg();
        int slot = event.getSlot();
        boolean right = event.isRightClick();
        boolean shift = event.isShiftClick();
        boolean isDrop = event.getClick() == ClickType.DROP || event.getClick() == ClickType.CONTROL_DROP;

        switch (slot) {
            case 10 -> {
                if (isDrop) {
                    inputManager.request(player, "Type the exact min interval in seconds:", input -> {
                        c.setInterval(parseIntSafe(input, c.getMinIntervalSeconds()), c.getMaxIntervalSeconds());
                        c.save();
                        openSettings(player);
                    });
                } else {
                    int delta = shift ? (right ? -300 : 300) : (right ? -30 : 30);
                    c.setInterval(c.getMinIntervalSeconds() + delta, c.getMaxIntervalSeconds());
                    c.save();
                    openSettings(player);
                }
            }
            case 11 -> {
                if (isDrop) {
                    inputManager.request(player, "Type the exact max interval in seconds:", input -> {
                        c.setInterval(c.getMinIntervalSeconds(), parseIntSafe(input, c.getMaxIntervalSeconds()));
                        c.save();
                        openSettings(player);
                    });
                } else {
                    int delta = shift ? (right ? -300 : 300) : (right ? -30 : 30);
                    c.setInterval(c.getMinIntervalSeconds(), c.getMaxIntervalSeconds() + delta);
                    c.save();
                    openSettings(player);
                }
            }
            case 12 -> {
                c.setCratesPerDrop(c.getMinCratesPerDrop() + (right ? -1 : 1), c.getMaxCratesPerDrop());
                c.save();
                openSettings(player);
            }
            case 13 -> {
                c.setCratesPerDrop(c.getMinCratesPerDrop(), c.getMaxCratesPerDrop() + (right ? -1 : 1));
                c.save();
                openSettings(player);
            }
            case 14 -> {
                int delta = shift ? (right ? -5 : 5) : (right ? -1 : 1);
                c.setMaxActiveCrates(c.getMaxActiveCrates() + delta);
                c.save();
                openSettings(player);
            }
            case 15 -> {
                c.setCrateLifetimeMinutes(c.getCrateLifetimeMinutes() + (right ? -5 : 5));
                c.save();
                openSettings(player);
            }
            case 16 -> {
                int delta = shift ? (right ? -250 : 250) : (right ? -50 : 50);
                c.setSpawnRadius(c.getSpawnRadius() + delta);
                c.save();
                openSettings(player);
            }
            case 19 -> inputManager.request(player, "Type a block material name for crates (e.g. CHEST, BARREL):", input -> {
                Material m = Material.matchMaterial(input.trim().toUpperCase());
                if (m == null || !m.isBlock()) {
                    player.sendMessage(ChatColor.RED + "Unknown block material.");
                    return;
                }
                c.setCrateBlock(m);
                c.save();
                openSettings(player);
            });
            case 20 -> {
                c.setParticleEnabled(!c.isParticleEnabled());
                c.save();
                openSettings(player);
            }
            case 21 -> inputManager.request(player, "Type a particle name (e.g. TOTEM, FLAME, HEART):", input -> {
                c.setParticleEffect(input.trim().toUpperCase());
                c.save();
                openSettings(player);
            });
            case 22 -> inputManager.request(player, "Type a sound name (e.g. ENTITY_PLAYER_LEVELUP):", input -> {
                c.setOpenSound(input.trim().toUpperCase());
                c.save();
                openSettings(player);
            });
            case 23 -> {
                c.setBroadcastSpawn(!c.isBroadcastSpawn());
                c.save();
                openSettings(player);
            }
            case 24 -> {
                c.setBroadcastOpen(!c.isBroadcastOpen());
                c.save();
                openSettings(player);
            }
            case 28 -> inputManager.request(player, "Type a world name to ADD or REMOVE from the enabled list (toggles):", input -> {
                List<String> worlds = new ArrayList<>(c.getWorlds());
                String name = input.trim();
                if (worlds.contains(name)) {
                    worlds.remove(name);
                    player.sendMessage(ChatColor.YELLOW + "Removed world '" + name + "'.");
                } else {
                    worlds.add(name);
                    player.sendMessage(ChatColor.GREEN + "Added world '" + name + "'.");
                }
                c.setWorlds(worlds);
                c.save();
                openSettings(player);
            });
            case 40 -> openMainMenu(player);
            default -> {
            }
        }
    }

    private void handleActiveCrates(Player player, InventoryClickEvent event, ActiveCratesHolder h) {
        int slot = event.getSlot();
        List<ActiveCrate> list = new ArrayList<>(crates().getActiveCrates());
        if (slot < PAGE_SIZE) {
            int index = h.page * PAGE_SIZE + slot;
            if (index < list.size() && event.isShiftClick()) {
                crates().removeCrate(list.get(index), true);
                openActiveCrates(player, h.page);
            }
            return;
        }
        switch (slot) {
            case 45 -> {
                if (h.page > 0) openActiveCrates(player, h.page - 1);
            }
            case 49 -> openMainMenu(player);
            case 53 -> {
                if ((h.page + 1) * PAGE_SIZE < list.size()) openActiveCrates(player, h.page + 1);
            }
            default -> {
            }
        }
    }

    // =========================================================
    // Helpers
    // =========================================================

    private int parseIntSafe(String input, int fallback) {
        try {
            return Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private ItemStack navItem(String name, boolean enabled) {
        ItemBuilder b = new ItemBuilder(enabled ? Material.ARROW : Material.GRAY_DYE);
        return b.name(enabled ? name : "&7(none)").build();
    }

    private void fillBorder(Inventory inv) {
        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        // simple border for 27/36/45 slot menus: first and last row
        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            boolean topRow = i < 9;
            boolean bottomRow = i >= size - 9;
            if ((topRow || bottomRow) && inv.getItem(i) == null) {
                inv.setItem(i, filler);
            }
        }
    }
}

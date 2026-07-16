package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import com.customboss.boss.BossData;
import com.customboss.gui.MenuHolder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;

public class GuiListener implements Listener {

    private final CustomBossPlugin plugin;

    public GuiListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof MenuHolder)) return;
        MenuHolder holder = (MenuHolder) e.getInventory().getHolder();
        Player player = (Player) e.getWhoClicked();

        // Equipment & Loot menus allow item placement in their designated top slots
        boolean allowItemMovement =
                (holder.getType() == MenuHolder.MenuType.EQUIPMENT && isEquipSlot(e.getRawSlot()))
                || (holder.getType() == MenuHolder.MenuType.LOOT && e.getRawSlot() >= 0 && e.getRawSlot() < 45);

        if (!allowItemMovement) {
            e.setCancelled(true);
        }

        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        switch (holder.getType()) {
            case MAIN -> handleMain(e, player, holder, clicked);
            case BOSS_EDITOR -> handleBossEditor(e, player, holder, clicked);
            case MOB_SELECT -> handleMobSelect(e, player, holder, clicked);
            case EFFECTS -> handleEffects(e, player, holder, clicked);
            case EQUIPMENT -> {
                if (e.getRawSlot() == 22) { // Save & Back button
                    e.setCancelled(true);
                    // Saving happens in onClose (fired automatically when we open the next inventory below).
                    plugin.getGuiManager().openBossEditor(player, holder.getBossId());
                }
            }
            case LOOT -> handleLoot(e, player, holder, clicked);
            default -> { }
        }
    }

    private boolean isEquipSlot(int slot) {
        for (int s : new int[]{10, 11, 12, 13, 14, 15}) if (s == slot) return true;
        return false;
    }

    private void handleMain(InventoryClickEvent e, Player player, MenuHolder holder, ItemStack clicked) {
        if (clicked.getType() == Material.EMERALD) {
            plugin.getChatInputManager().request(player, "Enter a unique ID for the new boss:", (text) -> {
                String id = text.trim().replaceAll("\\s+", "_");
                if (plugin.getBossManager().getBoss(id) != null) {
                    player.sendMessage(ChatColor.RED + "A boss with that ID already exists.");
                    return;
                }
                BossData data = plugin.getBossManager().createBoss(id);
                player.sendMessage(ChatColor.GREEN + "Created boss '" + id + "'.");
                plugin.getGuiManager().openBossEditor(player, data.getId());
            });
            return;
        }
        if (clicked.getType() == Material.ARROW) {
            String name = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
            int page = holder.getPage() + (name.contains("Next") ? 1 : -1);
            plugin.getGuiManager().openMainMenu(player, Math.max(0, page));
            return;
        }
        String bossId = plugin.getGuiManager().getTaggedBossId(clicked);
        if (bossId != null) {
            plugin.getGuiManager().openBossEditor(player, bossId);
        }
    }

    private void handleBossEditor(InventoryClickEvent e, Player player, MenuHolder holder, ItemStack clicked) {
        String bossId = holder.getBossId();
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;
        int slot = e.getRawSlot();

        switch (slot) {
            case 10 -> plugin.getGuiManager().openMobSelect(player, bossId, 0);
            case 11 -> plugin.getChatInputManager().request(player, "Enter max health (number):", text -> {
                try {
                    data.setMaxHealth(Double.parseDouble(text));
                    plugin.getBossManager().saveAll();
                    player.sendMessage(ChatColor.GREEN + "Health updated.");
                } catch (NumberFormatException ex) {
                    player.sendMessage(ChatColor.RED + "Invalid number.");
                }
                plugin.getGuiManager().openBossEditor(player, bossId);
            });
            case 12 -> plugin.getChatInputManager().request(player, "Enter melee damage (number):", text -> {
                try {
                    data.setDamage(Double.parseDouble(text));
                    plugin.getBossManager().saveAll();
                    player.sendMessage(ChatColor.GREEN + "Damage updated.");
                } catch (NumberFormatException ex) {
                    player.sendMessage(ChatColor.RED + "Invalid number.");
                }
                plugin.getGuiManager().openBossEditor(player, bossId);
            });
            case 13 -> plugin.getChatInputManager().request(player, "Enter display name (supports & color codes):", text -> {
                data.setDisplayName(text);
                plugin.getBossManager().saveAll();
                player.sendMessage(ChatColor.GREEN + "Name updated.");
                plugin.getGuiManager().openBossEditor(player, bossId);
            });
            case 14 -> plugin.getGuiManager().openEffectsMenu(player, bossId);
            case 15 -> plugin.getGuiManager().openEquipmentMenu(player, bossId);
            case 16 -> plugin.getGuiManager().openLootMenu(player, bossId);
            case 19 -> plugin.getChatInputManager().request(player, "Enter total economy reward for killing this boss:", text -> {
                try {
                    data.setEconomyReward(Double.parseDouble(text));
                    plugin.getBossManager().saveAll();
                    player.sendMessage(ChatColor.GREEN + "Economy reward updated.");
                } catch (NumberFormatException ex) {
                    player.sendMessage(ChatColor.RED + "Invalid number.");
                }
                plugin.getGuiManager().openBossEditor(player, bossId);
            });
            case 20 -> {
                data.setSpawnLocation(player.getLocation());
                plugin.getBossManager().saveAll();
                plugin.getBossManager().scheduleAutoSpawn(data);
                player.sendMessage(ChatColor.GREEN + "Spawn location set to your current position.");
                plugin.getGuiManager().openBossEditor(player, bossId);
            }
            case 21 -> plugin.getChatInputManager().request(player, "Enter auto-spawn interval in seconds (0 = disabled):", text -> {
                try {
                    data.setSpawnIntervalSeconds(Long.parseLong(text.trim()));
                    plugin.getBossManager().saveAll();
                    plugin.getBossManager().scheduleAutoSpawn(data);
                    player.sendMessage(ChatColor.GREEN + "Spawn interval updated.");
                } catch (NumberFormatException ex) {
                    player.sendMessage(ChatColor.RED + "Invalid number.");
                }
                plugin.getGuiManager().openBossEditor(player, bossId);
            });
            case 22 -> {
                data.setAutoSpawnEnabled(!data.isAutoSpawnEnabled());
                plugin.getBossManager().saveAll();
                plugin.getBossManager().scheduleAutoSpawn(data);
                plugin.getGuiManager().openBossEditor(player, bossId);
            }
            case 23 -> {
                if (!data.hasSpawnLocation()) {
                    player.sendMessage(ChatColor.RED + "Set a spawn location first.");
                } else {
                    LivingEntity spawned = plugin.getBossManager().spawnBoss(data);
                    if (spawned != null) player.sendMessage(ChatColor.GREEN + "Boss spawned.");
                }
                plugin.getGuiManager().openBossEditor(player, bossId);
            }
            case 31 -> {
                plugin.getBossManager().deleteBoss(bossId);
                player.sendMessage(ChatColor.RED + "Boss '" + bossId + "' deleted.");
                plugin.getGuiManager().openMainMenu(player, 0);
            }
            case 49 -> plugin.getGuiManager().openMainMenu(player, 0);
            default -> { }
        }
    }

    private void handleMobSelect(InventoryClickEvent e, Player player, MenuHolder holder, ItemStack clicked) {
        String bossId = holder.getBossId();
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        if (clicked.getType() == Material.BARRIER) {
            plugin.getGuiManager().openBossEditor(player, bossId);
            return;
        }
        if (clicked.getType() == Material.ARROW) {
            ItemMeta meta = clicked.getItemMeta();
            boolean next = meta != null && ChatColor.stripColor(meta.getDisplayName()).contains("Next");
            plugin.getGuiManager().openMobSelect(player, bossId, Math.max(0, holder.getPage() + (next ? 1 : -1)));
            return;
        }
        String mobType = plugin.getGuiManager().getTaggedMobType(clicked);
        if (mobType != null) {
            try {
                data.setEntityType(EntityType.valueOf(mobType));
                plugin.getBossManager().saveAll();
                player.sendMessage(ChatColor.GREEN + "Mob type set to " + mobType + ".");
            } catch (IllegalArgumentException ignored) { }
            plugin.getGuiManager().openBossEditor(player, bossId);
        }
    }

    private void handleEffects(InventoryClickEvent e, Player player, MenuHolder holder, ItemStack clicked) {
        String bossId = holder.getBossId();
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        if (clicked.getType() == Material.ARROW) {
            plugin.getGuiManager().openBossEditor(player, bossId);
            return;
        }

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return;
        String typeName = ChatColor.stripColor(meta.getDisplayName());
        PotionEffectType type = PotionEffectType.getByName(typeName);
        if (type == null) return;

        Integer current = data.getEffects().get(type);
        if (e.getClick() == ClickType.RIGHT) {
            data.getEffects().remove(type);
        } else {
            if (current == null) {
                data.getEffects().put(type, 0);
            } else {
                data.getEffects().put(type, Math.min(current + 1, 9)); // cap at level X
            }
        }
        plugin.getBossManager().saveAll();
        plugin.getGuiManager().openEffectsMenu(player, bossId);
    }

    private void handleLoot(InventoryClickEvent e, Player player, MenuHolder holder, ItemStack clicked) {
        String bossId = holder.getBossId();

        if (e.getRawSlot() == 49) {
            e.setCancelled(true);
            // Saving happens in onClose (fired automatically when we open the next inventory below),
            // so we don't save here too - doing both would wipe custom drop-chance overrides.
            plugin.getGuiManager().openBossEditor(player, bossId);
            return;
        }

        if (e.getRawSlot() >= 0 && e.getRawSlot() < 45 && e.getClick() == ClickType.RIGHT) {
            e.setCancelled(true);
            int slot = e.getRawSlot();
            // Note: request() closes the inventory, which fires onClose and saves the current
            // item/chance state first. Once the chat reply comes back we mutate the already-saved
            // LootEntry directly (by slot index) rather than the transient override map, since the
            // override map gets rebuilt from saved data every time openLootMenu() runs.
            plugin.getChatInputManager().request(player, "Enter drop chance % for this item (0-100):", text -> {
                try {
                    double chance = Math.max(0, Math.min(100, Double.parseDouble(text)));
                    BossData data = plugin.getBossManager().getBoss(bossId);
                    if (data != null && slot < data.getLootTable().size()) {
                        data.getLootTable().get(slot).setChance(chance);
                        plugin.getBossManager().saveAll();
                        player.sendMessage(ChatColor.GREEN + "Drop chance set to " + chance + "%.");
                    } else {
                        player.sendMessage(ChatColor.RED + "That slot is no longer valid - try again.");
                    }
                } catch (NumberFormatException ex) {
                    player.sendMessage(ChatColor.RED + "Invalid number.");
                }
                plugin.getGuiManager().openLootMenu(player, bossId);
            });
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof MenuHolder)) return;
        MenuHolder holder = (MenuHolder) e.getInventory().getHolder();
        BossData data = plugin.getBossManager().getBoss(holder.getBossId());
        if (data == null) return;

        if (holder.getType() == MenuHolder.MenuType.EQUIPMENT) {
            plugin.getGuiManager().saveEquipmentFromInventory(e.getInventory(), data);
            plugin.getBossManager().saveAll();
        } else if (holder.getType() == MenuHolder.MenuType.LOOT) {
            plugin.getGuiManager().saveLootFromInventory(e.getInventory(), data, holder.getBossId());
            plugin.getBossManager().saveAll();
        }
    }
}

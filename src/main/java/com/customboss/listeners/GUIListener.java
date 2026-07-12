package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import com.customboss.gui.*;
import com.customboss.gui.holder.GUIHolder;
import com.customboss.manager.ActiveBossManager;
import com.customboss.manager.BossManager;
import com.customboss.model.ActiveBoss;
import com.customboss.model.BossTemplate;
import com.customboss.util.InputManager;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

public class GUIListener implements Listener {

    private final CustomBossPlugin plugin;
    private final BossManager bossManager;
    private final ActiveBossManager activeBossManager;
    private final InputManager inputManager;

    public GUIListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.bossManager = plugin.getBossManager();
        this.activeBossManager = plugin.getActiveBossManager();
        this.inputManager = plugin.getInputManager();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof GUIHolder)) return;
        GUIHolder h = (GUIHolder) holder;
        // Only equipment GUI allows placing items into the top inventory
        if (h.getType() != GUIHolder.Type.EQUIPMENT) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder rawHolder = event.getInventory().getHolder();
        if (!(rawHolder instanceof GUIHolder)) return;

        GUIHolder holder = (GUIHolder) rawHolder;
        Player player = (Player) event.getWhoClicked();

        switch (holder.getType()) {
            case MAIN_MENU:
                handleMainMenu(event, player, holder);
                break;
            case MOB_TYPE:
                handleMobType(event, player, holder);
                break;
            case EFFECTS:
                handleEffects(event, player, holder);
                break;
            case EQUIPMENT:
                handleEquipment(event, player, holder);
                break;
            case BOSS_LIST:
                handleBossList(event, player);
                break;
        }
    }

    private void handleMainMenu(InventoryClickEvent event, Player player, GUIHolder holder) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        BossTemplate t = bossManager.get(holder.getBossId());
        if (t == null) { player.closeInventory(); return; }

        if (slot == MainMenuGUI.SLOT_MOB_TYPE) {
            MobTypeGUI.open(player, t.getId());
        } else if (slot == MainMenuGUI.SLOT_HEALTH) {
            inputManager.await(player.getUniqueId(), t.getId(), InputManager.InputType.HEALTH);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new health value in chat (number). Type 'cancel' to abort.");
        } else if (slot == MainMenuGUI.SLOT_DAMAGE) {
            inputManager.await(player.getUniqueId(), t.getId(), InputManager.InputType.DAMAGE);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new damage value in chat (number). Type 'cancel' to abort.");
        } else if (slot == MainMenuGUI.SLOT_NAME) {
            inputManager.await(player.getUniqueId(), t.getId(), InputManager.InputType.NAME);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new display name in chat (& color codes allowed). Type 'cancel' to abort.");
        } else if (slot == MainMenuGUI.SLOT_SPEED) {
            inputManager.await(player.getUniqueId(), t.getId(), InputManager.InputType.SPEED);
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new movement speed (e.g. 0.25) in chat. Type 'cancel' to abort.");
        } else if (slot == MainMenuGUI.SLOT_EFFECTS) {
            EffectsGUI.open(player, t);
        } else if (slot == MainMenuGUI.SLOT_EQUIPMENT) {
            EquipmentGUI.open(player, t);
        } else if (slot == MainMenuGUI.SLOT_GLOWING) {
            t.setGlowing(!t.isGlowing());
            bossManager.saveAll();
            MainMenuGUI.open(player, t);
        } else if (slot == MainMenuGUI.SLOT_BAR_COLOR) {
            t.setBarColor(MainMenuGUI.nextColor(t.getBarColor()));
            bossManager.saveAll();
            MainMenuGUI.open(player, t);
        } else if (slot == MainMenuGUI.SLOT_SPAWN) {
            ActiveBoss active = activeBossManager.spawn(t, player.getLocation());
            player.sendMessage(ChatColor.GREEN + "Spawned boss '" + t.getId() + "'!");
            if (plugin.getConfig().getBoolean("broadcast-on-spawn", true)) {
                plugin.getServer().broadcastMessage(ChatColor.RED + "" + ChatColor.BOLD + ChatColor.translateAlternateColorCodes('&', t.getDisplayName())
                        + ChatColor.RESET + ChatColor.RED + " has spawned!");
            }
            player.closeInventory();
        } else if (slot == MainMenuGUI.SLOT_DELETE) {
            bossManager.delete(t.getId());
            player.sendMessage(ChatColor.RED + "Deleted boss '" + t.getId() + "'.");
            player.closeInventory();
        } else if (slot == MainMenuGUI.SLOT_CLOSE) {
            player.closeInventory();
        }
    }

    private void handleMobType(InventoryClickEvent event, Player player, GUIHolder holder) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        BossTemplate t = bossManager.get(holder.getBossId());
        if (t == null) { player.closeInventory(); return; }

        if (slot == MobTypeGUI.SLOT_BACK) {
            MainMenuGUI.open(player, t);
            return;
        }

        EntityType type = MobTypeGUI.typeAtSlot(slot);
        if (type != null) {
            t.setMobType(type);
            bossManager.saveAll();
            player.sendMessage(ChatColor.GREEN + "Mob type set to " + type.name());
            MainMenuGUI.open(player, t);
        }
    }

    private void handleEffects(InventoryClickEvent event, Player player, GUIHolder holder) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        BossTemplate t = bossManager.get(holder.getBossId());
        if (t == null) { player.closeInventory(); return; }

        if (slot == EffectsGUI.SLOT_BACK) {
            MainMenuGUI.open(player, t);
            return;
        }

        String[] names = EffectsGUI.effectNamesAtSlot(slot);
        if (names == null) return;
        PotionEffectType type = EffectsGUI.resolve(names);
        if (type == null) return;

        int current = t.getEffectLevel(type);
        int updated;
        if (event.getClick() == ClickType.RIGHT) {
            updated = Math.max(0, current - 1);
        } else {
            updated = current >= EffectsGUI.MAX_AMPLIFIER ? 0 : current + 1;
        }
        t.setEffectLevel(type, updated);
        bossManager.saveAll();
        EffectsGUI.open(player, t);
    }

    private void handleEquipment(InventoryClickEvent event, Player player, GUIHolder holder) {
        int slot = event.getRawSlot();
        BossTemplate t = bossManager.get(holder.getBossId());
        if (t == null) { player.closeInventory(); return; }

        // Allow free item movement within the equipment slots + player's own inventory,
        // but intercept clicks on the Confirm button and prevent touching filler slots.
        Inventory topInv = event.getView().getTopInventory();
        boolean clickedTop = slot >= 0 && slot < topInv.getSize();

        if (clickedTop) {
            boolean isEquipSlot = slot == EquipmentGUI.SLOT_HELMET || slot == EquipmentGUI.SLOT_CHEST
                    || slot == EquipmentGUI.SLOT_LEGS || slot == EquipmentGUI.SLOT_BOOTS
                    || slot == EquipmentGUI.SLOT_MAINHAND || slot == EquipmentGUI.SLOT_OFFHAND;

            if (slot == EquipmentGUI.SLOT_CONFIRM) {
                event.setCancelled(true);
                t.setHelmet(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_HELMET)));
                t.setChestplate(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_CHEST)));
                t.setLeggings(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_LEGS)));
                t.setBoots(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_BOOTS)));
                t.setMainHand(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_MAINHAND)));
                t.setOffHand(cleanIfPlaceholder(topInv.getItem(EquipmentGUI.SLOT_OFFHAND)));
                bossManager.saveAll();
                player.sendMessage(ChatColor.GREEN + "Equipment saved!");
                MainMenuGUI.open(player, t);
                return;
            }

            if (!isEquipSlot) {
                event.setCancelled(true); // block clicking filler glass
            }
        }
        // else: clicks in the player's own inventory are left alone
    }

    private ItemStack cleanIfPlaceholder(ItemStack item) {
        if (item == null) return null;
        if (item.getType() == Material.GRAY_STAINED_GLASS_PANE) return null;
        if (item.hasItemMeta() && item.getItemMeta().hasLore()
                && item.getItemMeta().getLore() != null
                && !item.getItemMeta().getLore().isEmpty()
                && item.getItemMeta().getLore().get(0).contains("placeholder")) {
            return null;
        }
        return item;
    }

    private void handleBossList(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == BossListGUI.SLOT_CREATE_NEW) {
            player.closeInventory();
            player.sendMessage(ChatColor.YELLOW + "Type the new boss's unique ID in chat (no spaces). Type 'cancel' to abort.");
            inputManager.await(player.getUniqueId(), "__NEW__", InputManager.InputType.NAME);
            return;
        }

        String id = BossListGUI.idAtSlot(bossManager, slot);
        if (id == null) return;
        BossTemplate t = bossManager.get(id);
        if (t == null) return;

        if (event.isShiftClick()) {
            activeBossManager.spawn(t, player.getLocation());
            player.sendMessage(ChatColor.GREEN + "Spawned boss '" + id + "'!");
            player.closeInventory();
        } else if (event.isRightClick()) {
            bossManager.delete(id);
            player.sendMessage(ChatColor.RED + "Deleted boss '" + id + "'.");
            BossListGUI.open(player, bossManager);
        } else {
            MainMenuGUI.open(player, t);
        }
    }
}

package im.manus.smartshop.trade;

import im.manus.smartshop.SmartShop;
import java.util.Map;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class TradeListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.startsWith(TradeGUI.TITLE_PREFIX)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        TradeManager tradeManager = SmartShop.getInstance().getTradeManager();
        TradeSession session = tradeManager.getSession(player.getUniqueId());
        if (session == null) {
            event.setCancelled(true);
            return;
        }

        int rawSlot = event.getRawSlot();
        boolean clickedTop = rawSlot >= 0 && rawSlot < event.getView().getTopInventory().getSize();

        if (!clickedTop) {
            if (event.isShiftClick()) {
                // Default shift-click-to-top-inventory behavior would dump into the first
                // available slot across the ENTIRE top inventory (including the their-offer
                // mirror, money buttons, and filler) - not just the 9 offer slots. Block it;
                // players place items into their offer by picking them up and clicking slots 0-8.
                event.setCancelled(true);
                player.sendMessage("\u00a7cShift-click doesn't work here \u2014 drag items into your offer slots directly.");
                return;
            }
            // A normal (non-shift) click in the player's own inventory just picks up/places an
            // item in their bag and never touches the trade offer, so nothing to reconcile.
            return;
        }

        boolean inYourSlots = contains(TradeGUI.YOUR_SLOTS, rawSlot);
        boolean inTheirSlots = contains(TradeGUI.THEIR_SLOTS, rawSlot);

        if (inTheirSlots) {
            // Read-only mirror of the other player's offer - never allow taking from here.
            event.setCancelled(true);
            return;
        }

        if (!inYourSlots) {
            // Any click on the control row (money/lock/cancel buttons or filler) is handled
            // explicitly below and should never move an item.
            event.setCancelled(true);
        }

        if (session.isLocked(player.getUniqueId()) && inYourSlots) {
            // Can't rearrange your offer once you've locked in without unlocking first.
            event.setCancelled(true);
            player.sendMessage("\u00a7cUnlock your offer before changing it.");
            return;
        }

        if (inYourSlots) {
            // Let the item move happen normally (into/out of/within slots 0-8), then mirror
            // the change into the backing session inventory and clear both locks.
            Bukkit.getScheduler().runTask(SmartShop.getInstance(), () -> this.reconcileAfterEdit(session, player));
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        ItemMeta meta = clicked.getItemMeta();
        if (!meta.getPersistentDataContainer().has(TradeGUI.TRADE_ACTION_KEY, PersistentDataType.STRING)) return;
        String action = meta.getPersistentDataContainer().get(TradeGUI.TRADE_ACTION_KEY, PersistentDataType.STRING);

        switch (action) {
            case "money_adjust": {
                if (session.isLocked(player.getUniqueId())) {
                    player.sendMessage("\u00a7cUnlock your offer before changing it.");
                    break;
                }
                double current = session.getMoneyOffered(player.getUniqueId());
                double newAmount;
                if (event.isRightClick()) {
                    newAmount = 0.0;
                } else {
                    double delta = event.isShiftClick() ? 100.0 : 10.0;
                    newAmount = current + delta;
                }
                Economy econ = SmartShop.getEcon();
                double balance = econ.getBalance(player);
                if (newAmount > balance) {
                    player.sendMessage("\u00a7cYou only have \u00a7f$" + String.format("%.2f", balance) + "\u00a7c available.");
                    newAmount = balance;
                }
                session.setMoneyOffered(player.getUniqueId(), newAmount);
                this.refreshBoth(session);
                break;
            }
            case "toggle_lock": {
                boolean newLock = !session.isLocked(player.getUniqueId());
                session.setLocked(player.getUniqueId(), newLock);
                this.refreshBoth(session);
                if (session.bothLocked()) {
                    this.executeTrade(session);
                }
                break;
            }
            case "cancel_trade": {
                this.cancelTrade(session, player.getUniqueId());
                break;
            }
            default:
                break;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.startsWith(TradeGUI.TITLE_PREFIX)) return;
        int topSize = event.getView().getTopInventory().getSize();
        for (int slot : event.getRawSlots()) {
            if (slot < topSize && !contains(TradeGUI.YOUR_SLOTS, slot)) {
                event.setCancelled(true);
                return;
            }
        }
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        TradeManager tradeManager = SmartShop.getInstance().getTradeManager();
        TradeSession session = tradeManager.getSession(player.getUniqueId());
        if (session != null && session.isLocked(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage("\u00a7cUnlock your offer before changing it.");
            return;
        }
        if (session != null) {
            Bukkit.getScheduler().runTask(SmartShop.getInstance(), () -> this.reconcileAfterEdit(session, player));
        }
    }

    /** Copies the visible your-offer slots back into the session's backing inventory and clears both locks. */
    private void reconcileAfterEdit(TradeSession session, Player player) {
        if (!session.involves(player.getUniqueId()) || session.isCompleted()) return;
        Inventory display = player.getOpenInventory().getTopInventory();
        String title = player.getOpenInventory().getTitle();
        if (title == null || !title.startsWith(TradeGUI.TITLE_PREFIX)) return;

        Inventory backing = session.getInventoryFor(player.getUniqueId());
        for (int i = 0; i < TradeGUI.YOUR_SLOTS.length; ++i) {
            backing.setItem(i, display.getItem(TradeGUI.YOUR_SLOTS[i]));
        }
        session.clearLocks();
        this.refreshBoth(session);
    }

    private void refreshBoth(TradeSession session) {
        this.refreshFor(session, session.getPlayerA());
        this.refreshFor(session, session.getPlayerB());
    }

    private void refreshFor(TradeSession session, UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return;
        String title = player.getOpenInventory().getTitle();
        if (title == null || !title.startsWith(TradeGUI.TITLE_PREFIX)) return;
        TradeGUI.refresh(session, uuid, player.getOpenInventory().getTopInventory());
    }

    private void executeTrade(TradeSession session) {
        Player playerA = Bukkit.getPlayer(session.getPlayerA());
        Player playerB = Bukkit.getPlayer(session.getPlayerB());
        if (playerA == null || playerB == null) {
            // One side disconnected between locking - abort safely and return items below.
            this.cancelTrade(session, session.getPlayerA());
            return;
        }

        Economy econ = SmartShop.getEcon();
        double moneyA = session.getMoneyOffered(session.getPlayerA());
        double moneyB = session.getMoneyOffered(session.getPlayerB());

        if (moneyA > 0 && !econ.has(playerA, moneyA)) {
            playerA.sendMessage("\u00a7cYou no longer have enough money to cover your offer. Trade cancelled.");
            playerB.sendMessage("\u00a7c" + playerA.getName() + " no longer has enough money. Trade cancelled.");
            this.cancelTrade(session, session.getPlayerA());
            return;
        }
        if (moneyB > 0 && !econ.has(playerB, moneyB)) {
            playerB.sendMessage("\u00a7cYou no longer have enough money to cover your offer. Trade cancelled.");
            playerA.sendMessage("\u00a7c" + playerB.getName() + " no longer has enough money. Trade cancelled.");
            this.cancelTrade(session, session.getPlayerB());
            return;
        }

        // Check both inventories have room for the incoming items before touching anything.
        ItemStack[] itemsFromA = TradeSession.snapshotItems(session.getInventoryA());
        ItemStack[] itemsFromB = TradeSession.snapshotItems(session.getInventoryB());

        if (!hasRoomFor(playerB, itemsFromA) || !hasRoomFor(playerA, itemsFromB)) {
            playerA.sendMessage("\u00a7cTrade cancelled - one of you doesn't have enough inventory space.");
            playerB.sendMessage("\u00a7cTrade cancelled - one of you doesn't have enough inventory space.");
            this.cancelTrade(session, session.getPlayerA());
            return;
        }

        session.setCompleted(true);

        if (moneyA > 0) {
            EconomyResponse withdrawA = econ.withdrawPlayer(playerA, moneyA);
            if (!withdrawA.transactionSuccess()) {
                this.abortAfterMoneyFailure(session, playerA, playerB, withdrawA.errorMessage);
                return;
            }
        }
        if (moneyB > 0) {
            EconomyResponse withdrawB = econ.withdrawPlayer(playerB, moneyB);
            if (!withdrawB.transactionSuccess()) {
                if (moneyA > 0) econ.depositPlayer(playerA, moneyA); // roll back A's withdrawal
                this.abortAfterMoneyFailure(session, playerA, playerB, withdrawB.errorMessage);
                return;
            }
        }
        if (moneyA > 0) econ.depositPlayer(playerB, moneyA);
        if (moneyB > 0) econ.depositPlayer(playerA, moneyB);

        clearInventory(session.getInventoryA());
        clearInventory(session.getInventoryB());
        giveAll(playerB, itemsFromA);
        giveAll(playerA, itemsFromB);

        playerA.closeInventory();
        playerB.closeInventory();
        playerA.sendMessage("\u00a7aTrade with \u00a7f" + playerB.getName() + " \u00a7acomplete!");
        playerB.sendMessage("\u00a7aTrade with \u00a7f" + playerA.getName() + " \u00a7acomplete!");

        SmartShop.getInstance().getTradeManager().endSession(session);
    }

    private void abortAfterMoneyFailure(TradeSession session, Player playerA, Player playerB, String errorMessage) {
        playerA.sendMessage("\u00a7cTrade failed during the money transfer: " + errorMessage);
        playerB.sendMessage("\u00a7cTrade failed during the money transfer: " + errorMessage);
        session.setCompleted(false); // was optimistically set before the money transfer; undo so cancelTrade actually runs
        this.cancelTrade(session, session.getPlayerA());
    }

    private boolean hasRoomFor(Player player, ItemStack[] incoming) {
        int free = 0;
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot == null || slot.getType() == Material.AIR) free++;
        }
        int needed = 0;
        for (ItemStack stack : incoming) {
            if (stack != null && stack.getType() != Material.AIR) needed++;
        }
        return needed <= free;
    }

    private void giveAll(Player player, ItemStack[] items) {
        for (ItemStack stack : items) {
            if (stack == null || stack.getType() == Material.AIR) continue;
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            for (ItemStack drop : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    private void clearInventory(Inventory inv) {
        for (int i = 0; i < 27; ++i) {
            inv.setItem(i, null);
        }
    }

    /** Cancels a trade and returns each side's offered items to their own inventory. */
    public void cancelTrade(TradeSession session, UUID initiator) {
        if (session.isCompleted()) return;
        TradeManager tradeManager = SmartShop.getInstance().getTradeManager();
        session.setCompleted(true);
        tradeManager.endSession(session);

        returnItems(session.getPlayerA(), session.getInventoryA());
        returnItems(session.getPlayerB(), session.getInventoryB());

        Player playerA = Bukkit.getPlayer(session.getPlayerA());
        Player playerB = Bukkit.getPlayer(session.getPlayerB());
        if (playerA != null) {
            playerA.closeInventory();
            playerA.sendMessage("\u00a7cTrade cancelled.");
        }
        if (playerB != null) {
            playerB.closeInventory();
            playerB.sendMessage("\u00a7cTrade cancelled.");
        }
    }

    private void returnItems(UUID uuid, Inventory backing) {
        Player player = Bukkit.getPlayer(uuid);
        for (int i = 0; i < 27; ++i) {
            ItemStack stack = backing.getItem(i);
            if (stack == null || stack.getType() == Material.AIR) continue;
            if (player != null) {
                Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
                for (ItemStack drop : leftover.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), drop);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.startsWith(TradeGUI.TITLE_PREFIX)) return;
        if (!(event.getPlayer() instanceof Player)) return;
        Player player = (Player) event.getPlayer();
        TradeManager tradeManager = SmartShop.getInstance().getTradeManager();
        TradeSession session = tradeManager.getSession(player.getUniqueId());
        if (session == null || session.isCompleted()) return;
        // Either side closing the window (including via /trade cancel or just pressing Esc)
        // cancels the whole trade and returns items to both players.
        this.cancelTrade(session, player.getUniqueId());
    }

    private static boolean contains(int[] array, int value) {
        for (int v : array) {
            if (v == value) return true;
        }
        return false;
    }
}

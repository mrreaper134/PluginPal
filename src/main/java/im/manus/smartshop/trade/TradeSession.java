package im.manus.smartshop.trade;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Live state for a single trade between two players. Each side has its own 27-slot offer
 * grid, a money amount they're offering, and a "locked in" flag. Both sides must lock in
 * with matching contents visible before the trade executes; changing anything after
 * locking clears both locks so nobody can swap items in at the last second.
 */
public class TradeSession {
    private final UUID playerA;
    private final UUID playerB;
    private final Inventory inventoryA;
    private final Inventory inventoryB;

    private double moneyOfferedA = 0.0;
    private double moneyOfferedB = 0.0;
    private boolean lockedA = false;
    private boolean lockedB = false;
    private boolean completed = false;

    public TradeSession(UUID playerA, UUID playerB, Inventory inventoryA, Inventory inventoryB) {
        this.playerA = playerA;
        this.playerB = playerB;
        this.inventoryA = inventoryA;
        this.inventoryB = inventoryB;
    }

    public UUID getPlayerA() { return this.playerA; }
    public UUID getPlayerB() { return this.playerB; }
    public Inventory getInventoryA() { return this.inventoryA; }
    public Inventory getInventoryB() { return this.inventoryB; }

    public UUID getOther(UUID player) {
        return player.equals(this.playerA) ? this.playerB : this.playerA;
    }

    public Inventory getInventoryFor(UUID player) {
        return player.equals(this.playerA) ? this.inventoryA : this.inventoryB;
    }

    public Inventory getInventoryForOther(UUID player) {
        return player.equals(this.playerA) ? this.inventoryB : this.inventoryA;
    }

    public double getMoneyOffered(UUID player) {
        return player.equals(this.playerA) ? this.moneyOfferedA : this.moneyOfferedB;
    }

    public void setMoneyOffered(UUID player, double amount) {
        if (player.equals(this.playerA)) {
            this.moneyOfferedA = amount;
        } else {
            this.moneyOfferedB = amount;
        }
        this.clearLocks();
    }

    public boolean isLocked(UUID player) {
        return player.equals(this.playerA) ? this.lockedA : this.lockedB;
    }

    public void setLocked(UUID player, boolean locked) {
        if (player.equals(this.playerA)) {
            this.lockedA = locked;
        } else {
            this.lockedB = locked;
        }
    }

    public boolean bothLocked() {
        return this.lockedA && this.lockedB;
    }

    /** Call whenever either side's offer (items or money) changes, so a stale lock can't sneak through. */
    public void clearLocks() {
        this.lockedA = false;
        this.lockedB = false;
    }

    public boolean isCompleted() { return this.completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public boolean involves(UUID player) {
        return player.equals(this.playerA) || player.equals(this.playerB);
    }

    /** Copies non-empty, non-air items out of an offer inventory's item area (slots 0-26). */
    public static ItemStack[] snapshotItems(Inventory inv) {
        ItemStack[] copy = new ItemStack[27];
        for (int i = 0; i < 27; ++i) {
            ItemStack stack = inv.getItem(i);
            copy[i] = stack == null ? null : stack.clone();
        }
        return copy;
    }
}

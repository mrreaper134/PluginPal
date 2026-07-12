package com.customboss.gui.holder;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class GUIHolder implements InventoryHolder {

    public enum Type { MAIN_MENU, MOB_TYPE, EFFECTS, EQUIPMENT, BOSS_LIST }

    private final Type type;
    private final String bossId; // null for BOSS_LIST
    private Inventory inventory;

    public GUIHolder(Type type, String bossId) {
        this.type = type;
        this.bossId = bossId;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public Type getType() { return type; }
    public String getBossId() { return bossId; }
}

package com.customboss.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class MenuHolder implements InventoryHolder {

    public enum MenuType {
        MAIN, BOSS_EDITOR, MOB_SELECT, EFFECTS, EQUIPMENT, LOOT, CONFIRM_DELETE
    }

    private final MenuType type;
    private final String bossId;
    private final int page;
    private Inventory inventory;

    public MenuHolder(MenuType type, String bossId, int page) {
        this.type = type;
        this.bossId = bossId;
        this.page = page;
    }

    public MenuType getType() { return type; }
    public String getBossId() { return bossId; }
    public int getPage() { return page; }

    public void setInventory(Inventory inventory) { this.inventory = inventory; }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}

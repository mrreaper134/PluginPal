package com.example.landclaim.war.gui;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** Tags every GUI inventory with which page it is, so the click listener can route by holder identity. */
public class EditorHolder implements InventoryHolder {

    public enum Page { MAIN, GENERAL_CLAIMS, WAR_COSTS, WAR_MECHANICS, VICTORY }

    private final Page page;
    private Inventory inventory;

    public EditorHolder(Page page) {
        this.page = page;
    }

    public Page getPage() { return page; }

    public void setInventory(Inventory inventory) { this.inventory = inventory; }

    @Override
    public Inventory getInventory() { return inventory; }
}

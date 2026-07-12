package com.lootdrops.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Container for all the InventoryHolder marker types used by LootDrops menus.
 * Kept in a single file to avoid a large class-file sprawl.
 */
public class GUIHolders {

    public static abstract class BaseHolder implements InventoryHolder {
        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    public static class MainMenuHolder extends BaseHolder {
    }

    public static class CrateListHolder extends BaseHolder {
        public int page = 0;
    }

    public static class CrateEditorHolder extends BaseHolder {
        public final String crateId;

        public CrateEditorHolder(String crateId) {
            this.crateId = crateId;
        }
    }

    public static class LootListHolder extends BaseHolder {
        public final String crateId;
        public int page = 0;

        public LootListHolder(String crateId) {
            this.crateId = crateId;
        }
    }

    public static class LootItemHolder extends BaseHolder {
        public final String crateId;
        public final int index;

        public LootItemHolder(String crateId, int index) {
            this.crateId = crateId;
            this.index = index;
        }
    }

    public static class SettingsHolder extends BaseHolder {
    }

    public static class ActiveCratesHolder extends BaseHolder {
        public int page = 0;
    }
}

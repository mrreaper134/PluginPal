package im.manus.smartshop.model;

import java.util.List;
import org.bukkit.Material;

public class ShopCategory {
    private String id;
    private String displayName;
    private Material icon;
    private int slot;
    private List<String> items;

    public ShopCategory(String id, String displayName, Material icon, int slot, List<String> items) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.slot = slot;
        this.items = items;
    }

    public String getId() { return this.id; }
    public String getDisplayName() { return this.displayName; }
    public Material getIcon() { return this.icon; }
    public int getSlot() { return this.slot; }
    public List<String> getItems() { return this.items; }

    public void setId(String id) { this.id = id; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setIcon(Material icon) { this.icon = icon; }
    public void setSlot(int slot) { this.slot = slot; }
    public void setItems(List<String> items) { this.items = items; }
}

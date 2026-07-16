package im.manus.smartshop.model;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class ShopItem {
    private String id;
    private Material material;
    private double buyPrice;
    private double sellPrice;
    private boolean buyEnabled;
    private boolean sellEnabled;
    private String category;
    private List<String> lore;
    private int customModelData;

    public ShopItem(String id, Material material, double buyPrice, double sellPrice, boolean buyEnabled, boolean sellEnabled, String category, List<String> lore, int customModelData) {
        this.id = id;
        this.material = material;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.buyEnabled = buyEnabled;
        this.sellEnabled = sellEnabled;
        this.category = category;
        this.lore = lore;
        this.customModelData = customModelData;
    }

    public ItemStack getItemStack() {
        return new ItemStack(this.material);
    }

    public String getId() { return this.id; }
    public Material getMaterial() { return this.material; }
    public double getBuyPrice() { return this.buyPrice; }
    public double getSellPrice() { return this.sellPrice; }
    public boolean isBuyEnabled() { return this.buyEnabled; }
    public boolean isSellEnabled() { return this.sellEnabled; }
    public String getCategory() { return this.category; }
    public List<String> getLore() { return this.lore; }
    public int getCustomModelData() { return this.customModelData; }

    public void setId(String id) { this.id = id; }
    public void setMaterial(Material material) { this.material = material; }
    public void setBuyPrice(double buyPrice) { this.buyPrice = buyPrice; }
    public void setSellPrice(double sellPrice) { this.sellPrice = sellPrice; }
    public void setBuyEnabled(boolean buyEnabled) { this.buyEnabled = buyEnabled; }
    public void setSellEnabled(boolean sellEnabled) { this.sellEnabled = sellEnabled; }
    public void setCategory(String category) { this.category = category; }
    public void setLore(List<String> lore) { this.lore = lore; }
    public void setCustomModelData(int customModelData) { this.customModelData = customModelData; }
}

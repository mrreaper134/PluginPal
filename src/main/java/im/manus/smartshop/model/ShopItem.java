package im.manus.smartshop.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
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

    public ItemStack getItemStack() {
        ItemStack item = new ItemStack(material);
        // Meta handling would go here
        return item;
    }
}

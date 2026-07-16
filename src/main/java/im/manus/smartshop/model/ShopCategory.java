package im.manus.smartshop.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bukkit.Material;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ShopCategory {
    private String id;
    private String displayName;
    private Material icon;
    private int slot;
    private List<String> items;
}

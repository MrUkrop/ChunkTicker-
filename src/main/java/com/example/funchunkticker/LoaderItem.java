package com.example.funchunkticker;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class LoaderItem {

    private final FunChunkTickerPlugin plugin;
    private final NamespacedKey typeKey;

    public static final String VALUE_1X1 = "LOADER_1X1";
    public static final String VALUE_3X3 = "LOADER_3X3";

    public LoaderItem(FunChunkTickerPlugin plugin) {
        this.plugin = plugin;
        this.typeKey = new NamespacedKey(plugin, "loader_type");
    }

    public NamespacedKey getTypeKey() { return typeKey; }

    public ItemStack createLoader(boolean is3x3) {
        ItemStack item = new ItemStack(Material.LODESTONE);
        ItemMeta meta = item.getItemMeta();

        String name = is3x3 ? "Прогрузчик чанков 3×3" : "Прогрузчик чанков 1×1";
        meta.displayName(Component.text(name, NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));

        meta.lore(List.of(
                Component.text(is3x3 ? "Прогружает чанки" : "Прогружает чанк", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)
        ));

        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING,
                is3x3 ? VALUE_3X3 : VALUE_1X1);

        item.setItemMeta(meta);
        return item;
    }

    public String getLoaderType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
    }
}

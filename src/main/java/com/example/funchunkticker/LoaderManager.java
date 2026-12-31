package com.example.funchunkticker;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LoaderManager {

    private final FunChunkTickerPlugin plugin;

    private final Set<Location> activeLoaders = new HashSet<>();
    private final Map<Location, String> loaderTypes = new HashMap<>();
    private final File loadersFile;

    public LoaderManager(FunChunkTickerPlugin plugin) {
        this.plugin = plugin;
        this.loadersFile = new File(plugin.getDataFolder(), "loaders.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
    }

    public Set<Location> getActiveLoaders() { return activeLoaders; }

    public boolean isLoader(Block block) {
        if (block == null) return false;
        return block.getType() == Material.LODESTONE && activeLoaders.contains(block.getLocation());
    }

    public String getType(Block block) {
        return loaderTypes.get(block.getLocation());
    }

    public void activate(Block block, String type) {
        activeLoaders.add(block.getLocation());
        loaderTypes.put(block.getLocation(), type);
        applyTickets(block.getLocation(), type, true);
        saveLoaders();
    }

    public void deactivate(Block block) {
        String type = getType(block);
        if (type != null) applyTickets(block.getLocation(), type, false);
        activeLoaders.remove(block.getLocation());
        loaderTypes.remove(block.getLocation());
        saveLoaders();
    }

    private void applyTickets(Location loc, String type, boolean add) {
        World world = loc.getWorld();
        if (world == null) return;

        int cx = loc.getBlockX() >> 4;
        int cz = loc.getBlockZ() >> 4;

        if (LoaderItem.VALUE_3X3.equals(type)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (add) {
                        world.addPluginChunkTicket(cx + dx, cz + dz, plugin);
                        world.setChunkForceLoaded(cx + dx, cz + dz, true);
                    } else {
                        world.removePluginChunkTicket(cx + dx, cz + dz, plugin);
                        world.setChunkForceLoaded(cx + dx, cz + dz, false);
                    }
                }
            }
        } else {
            if (add) {
                world.addPluginChunkTicket(cx, cz, plugin);
                world.setChunkForceLoaded(cx, cz, true);
            } else {
                world.removePluginChunkTicket(cx, cz, plugin);
                world.setChunkForceLoaded(cx, cz, false);
            }
        }
    }

    public boolean hasLoaderInChunk(Location location) {
        int cx = location.getBlockX() >> 4;
        int cz = location.getBlockZ() >> 4;
        for (Location loaderLoc : activeLoaders) {
            if (loaderLoc.getWorld() != location.getWorld()) continue;
            if ((loaderLoc.getBlockX() >> 4) == cx && (loaderLoc.getBlockZ() >> 4) == cz) return true;
        }
        return false;
    }

    public void loadActiveLoaders() {
        if (!loadersFile.exists()) return;

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(loadersFile);
        List<?> list = yml.getList("loaders");
        if (list == null) return;

        for (Object obj : list) {
            if (!(obj instanceof String s)) continue;
            String[] parts = s.split(",");
            if (parts.length != 5) continue;

            try {
                World world = Bukkit.getWorld(parts[0]);
                if (world == null) continue;
                Location loc = new Location(world,
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                String type = parts[4];
                activeLoaders.add(loc);
                loaderTypes.put(loc, type);
                applyTickets(loc, type, true);
            } catch (Exception e) {
                plugin.getLogger().warning("Ошибка чтения прогрузчика: " + e.getMessage());
            }
        }
    }

    private void saveLoaders() {
        YamlConfiguration yml = new YamlConfiguration();
        List<String> list = new ArrayList<>();
        for (Location loc : activeLoaders) {
            if (loc.getWorld() == null) continue;
            String type = loaderTypes.getOrDefault(loc, LoaderItem.VALUE_1X1);
            list.add(loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ() + "," + type);
        }
        yml.set("loaders", list);
        try {
            yml.save(loadersFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить loaders.yml: " + e.getMessage());
        }
    }
}

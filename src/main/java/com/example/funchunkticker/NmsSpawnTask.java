package com.example.funchunkticker;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashSet;
import java.util.Set;

/**
 * Принудительно спавнит мобов из спавнеров в чанках прогрузчика,
 * если рядом нет игрока.
 * Работает только пока сервер тикает (нужен хотя бы 1 игрок онлайн,
 * либо pause-when-empty-seconds=-1 в server.properties).
 */
public class NmsSpawnTask extends BukkitRunnable {

    private final FunChunkTickerPlugin plugin;

    public NmsSpawnTask(FunChunkTickerPlugin plugin) { this.plugin = plugin; }

    @Override
    public void run() {
        int radius = plugin.getConfig().getInt("spawn-radius", 3);
        int attempts = plugin.getConfig().getInt("spawn-attempts", 3);

        Set<Location> toRemove = new HashSet<>();

        for (Location loaderLoc : new HashSet<>(plugin.getLoaderManager().getActiveLoaders())) {
            Block loaderBlock = loaderLoc.getBlock();
            if (!plugin.getLoaderManager().isLoader(loaderBlock)) {
                toRemove.add(loaderLoc);
                continue;
            }

            String type = plugin.getLoaderManager().getType(loaderBlock);
            int chunkRadius = LoaderItem.VALUE_3X3.equals(type) ? 1 : 0;

            World world = loaderLoc.getWorld();
            if (world == null) continue;

            int cx = loaderLoc.getBlockX() >> 4;
            int cz = loaderLoc.getBlockZ() >> 4;

            for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                    processChunk(world, cx + dx, cz + dz, radius, attempts);
                }
            }
        }

        for (Location loc : toRemove) {
            plugin.getLoaderManager().deactivate(loc.getBlock());
        }
    }

    private void processChunk(World world, int cx, int cz, int radius, int attempts) {
        int baseX = cx << 4;
        int baseZ = cz << 4;

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = world.getMinHeight(); y < world.getMaxHeight(); y++) {
                    Block block = world.getBlockAt(baseX + x, y, baseZ + z);
                    if (block.getType() != Material.SPAWNER) continue;

                    BlockState state = block.getState();
                    if (!(state instanceof CreatureSpawner spawner)) continue;

                    EntityType mobType = spawner.getSpawnedType();
                    if (mobType == null) continue;

                    if (hasPlayerNearby(block.getLocation(), 16)) continue;

                    for (int i = 0; i < attempts; i++) {
                        Location spawnLoc = findFreeSpot(block.getLocation(), radius);
                        if (spawnLoc == null) continue;

                        try {
                            world.spawnEntity(spawnLoc, mobType);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
        }
    }

    private boolean hasPlayerNearby(Location loc, int range) {
        return !loc.getWorld().getPlayers().stream()
                .filter(p -> p.getLocation().distanceSquared(loc) <= range * range)
                .toList().isEmpty();
    }

    private Location findFreeSpot(Location center, int radius) {
        for (int attempt = 0; attempt < 10; attempt++) {
            double dx = (Math.random() * 2 - 1) * radius;
            double dy = Math.random() * 2;
            double dz = (Math.random() * 2 - 1) * radius;

            Location loc = center.clone().add(dx, dy, dz);
            Block block = loc.getBlock();
            Block above = loc.clone().add(0, 1, 0).getBlock();

            if (block.getType().isAir() && above.getType().isAir()) {
                return loc;
            }
        }
        return null;
    }
}

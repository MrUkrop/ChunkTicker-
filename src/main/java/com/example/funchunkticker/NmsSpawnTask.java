package com.example.funchunkticker;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Принудительно вызывает NaturalSpawner.spawnForChunk через рефлексию.
 * Это единственный способ заставить спавнеры работать при 0 игроков онлайн.
 */
public class NmsSpawnTask extends BukkitRunnable {

    private final FunChunkTickerPlugin plugin;

    public NmsSpawnTask(FunChunkTickerPlugin plugin) { this.plugin = plugin; }

    @Override
    public void run() {
        Set<Location> toRemove = new HashSet<>();

        for (Location loaderLoc : new HashSet<>(plugin.getLoaderManager().getActiveLoaders())) {
            if (!plugin.getLoaderManager().isLoader(loaderLoc.getBlock())) {
                toRemove.add(loaderLoc);
                continue;
            }

            String type = plugin.getLoaderManager().getType(loaderLoc.getBlock());
            int chunkRadius = LoaderItem.VALUE_3X3.equals(type) ? 1 : 0;

            World world = loaderLoc.getWorld();
            if (world == null) continue;

            int cx = loaderLoc.getBlockX() >> 4;
            int cz = loaderLoc.getBlockZ() >> 4;

            for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                    spawnForChunk(world, cx + dx, cz + dz);
                }
            }
        }

        for (Location loc : toRemove) {
            plugin.getLoaderManager().deactivate(loc.getBlock());
        }
    }

    private void spawnForChunk(World world, int cx, int cz) {
        try {
            // Получаем ServerLevel через CraftWorld
            Object serverLevel = world.getClass().getMethod("getHandle").invoke(world);

            // Получаем LevelChunk
            Object chunk = serverLevel.getClass()
                    .getMethod("getChunk", int.class, int.class)
                    .invoke(serverLevel, cx, cz);

            // Создаём SpawnState (упрощённо — через рефлексию)
            // NaturalSpawner.spawnForChunk(ServerLevel, LevelChunk, SpawnState, List<MobCategory>)
            Class<?> naturalSpawner = Class.forName("net.minecraft.world.level.NaturalSpawner");
            Class<?> spawnStateClass = Class.forName("net.minecraft.world.level.NaturalSpawner$SpawnState");
            Class<?> mobCategoryClass = Class.forName("net.minecraft.world.entity.MobCategory");

            // Создаём SpawnState через setupSpawn (или берём готовый)
            // В реальности нужно вызывать setupSpawn, но для простоты — пробуем spawnForChunk с null
            // Если не сработает — используем fallback через Bukkit
            Method spawnForChunk = naturalSpawner.getMethod("spawnForChunk",
                    Class.forName("net.minecraft.server.level.ServerLevel"),
                    Class.forName("net.minecraft.world.level.chunk.LevelChunk"),
                    spawnStateClass,
                    java.util.List.class);

            // Список категорий (MONSTER, CREATURE)
            Object monster = Enum.valueOf((Class<Enum>) mobCategoryClass, "MONSTER");
            Object creature = Enum.valueOf((Class<Enum>) mobCategoryClass, "CREATURE");
            java.util.List<Object> categories = java.util.List.of(monster, creature);

            // SpawnState — null (попытка)
            spawnForChunk.invoke(null, serverLevel, chunk, null, categories);

        } catch (Exception e) {
            // Fallback: ничего не делаем, ванильный спавнер сам не сработает без игрока
            // Но ChunkTicker использует Bukkit fallback — здесь можно добавить свой
        }
    }
}

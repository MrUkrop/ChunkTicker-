package com.example.funchunkticker;

import org.bukkit.plugin.java.JavaPlugin;

public class FunChunkTickerPlugin extends JavaPlugin {

    private static FunChunkTickerPlugin instance;
    private LoaderItem loaderItem;
    private LoaderManager loaderManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        loaderItem = new LoaderItem(this);
        loaderManager = new LoaderManager(this);
        loaderManager.loadActiveLoaders();

        getServer().getPluginManager().registerEvents(new LoaderListener(this), this);

        if (getConfig().getBoolean("force-spawning", true)) {
            NmsSpawnTask task = new NmsSpawnTask(this);
            int interval = getConfig().getInt("spawn-interval", 400);
            task.runTaskTimer(this, interval, interval);
        }

        getLogger().info("FunChunkTicker включён.");
    }

    public static FunChunkTickerPlugin getInstance() { return instance; }
    public LoaderItem getLoaderItem() { return loaderItem; }
    public LoaderManager getLoaderManager() { return loaderManager; }
}

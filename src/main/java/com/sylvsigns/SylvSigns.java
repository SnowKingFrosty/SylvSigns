package com.sylvsigns;

import com.sylvsigns.adboard.AdBoardManager;
import com.sylvsigns.listeners.AdBoardListener;
import com.sylvsigns.commands.SylvBoardCommand;
import com.sylvsigns.listeners.MapPlacementListener;
import com.sylvsigns.listeners.WayfindingMapEditorListener;
import com.sylvsigns.wayfinding.WayfindingManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public class SylvSigns extends JavaPlugin {

    private static SylvSigns instance;
    private WayfindingManager wayfindingManager;
    private WayfindingMapEditorListener editorListener;
    private AdBoardManager adBoardManager;

    @Override
    public void onEnable() {
        instance = this;
        
        // Create data folder if it doesn't exist
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        
        // Create logos folder if it doesn't exist
        File logosFolder = new File(getDataFolder(), "logos");
        if (!logosFolder.exists()) {
            logosFolder.mkdirs();
        }
        
        // Create ads folder where users drop images for ad boards
        File adsFolder = new File(getDataFolder(), "ads");
        if (!adsFolder.exists()) {
            adsFolder.mkdirs();
        }

        // Save default config
        saveDefaultConfig();
        
        // Initialize wayfinding manager
        wayfindingManager = new WayfindingManager(this);
        editorListener = new WayfindingMapEditorListener(this);
        
        adBoardManager = new AdBoardManager(this);
        // Run next tick so all worlds and maps are available
        getServer().getScheduler().runTask(this, () -> {
            adBoardManager.loadAll();
            adBoardManager.startTicker();
        });

        // Register commands
        getCommand("sylvboard").setExecutor(new SylvBoardCommand(this));
        
        // Register event listeners
        getServer().getPluginManager().registerEvents(new MapPlacementListener(this), this);
        getServer().getPluginManager().registerEvents(editorListener, this);
        getServer().getPluginManager().registerEvents(new AdBoardListener(this), this);
        getServer().getPluginManager().registerEvents(adBoardManager, this);
        
        getLogger().info("§a✓ SylvSigns plugin enabled!");
        getLogger().info("§ePlace ad images in: " + adsFolder.getAbsolutePath());
        getLogger().info("§ePlace your logo.png in: " + logosFolder.getAbsolutePath());
    }

    @Override
    public void onDisable() {
        if (adBoardManager != null) {
            adBoardManager.stop();
        }
        getLogger().info("§cSylvSigns plugin disabled!");
    }

    public static SylvSigns getInstance() {
        return instance;
    }

    public WayfindingManager getWayfindingManager() {
        return wayfindingManager;
    }

    public AdBoardManager getAdBoardManager() {
        return adBoardManager;
    }

    public WayfindingMapEditorListener getEditorListener() {
        return editorListener;
    }
}

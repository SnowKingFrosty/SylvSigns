package com.sylvsigns;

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
        
        // Save default config
        saveDefaultConfig();
        
        // Initialize wayfinding manager
        wayfindingManager = new WayfindingManager(this);
        editorListener = new WayfindingMapEditorListener(this);
        
        // Register commands
        getCommand("sylvboard").setExecutor(new SylvBoardCommand(this));
        
        // Register event listeners
        getServer().getPluginManager().registerEvents(new MapPlacementListener(this), this);
        getServer().getPluginManager().registerEvents(editorListener, this);
        
        getLogger().info("§a✓ SylvSigns plugin enabled!");
        getLogger().info("§ePlace your logo.png in: " + logosFolder.getAbsolutePath());
    }

    @Override
    public void onDisable() {
        getLogger().info("§cSylvSigns plugin disabled!");
    }

    public static SylvSigns getInstance() {
        return instance;
    }

    public WayfindingManager getWayfindingManager() {
        return wayfindingManager;
    }

    public WayfindingMapEditorListener getEditorListener() {
        return editorListener;
    }
}

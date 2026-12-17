package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

public class MapPlacementListener implements Listener {

    private final SylvSigns plugin;

    public MapPlacementListener(SylvSigns plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        
        if (!event.getAction().isRightClick()) {
            return;
        }

        if (!event.hasBlock()) {
            return;
        }

        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        
        if (itemInHand == null || itemInHand.getType() != Material.FILLED_MAP) {
            return;
        }

        if (plugin.getAdBoardManager().isEditorItem(itemInHand)) {
            return;
        }

        MapMeta mapMeta = (MapMeta) itemInHand.getItemMeta();
        if (mapMeta == null || !mapMeta.hasMapView()) {
            return;
        }

        // Ad board maps are handled by AdBoardListener
        if (plugin.getAdBoardManager().isAdMap(mapMeta.getMapView())) {
            return;
        }

        event.setCancelled(true);

        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) {
            return;
        }

        // Get the face that was clicked
        org.bukkit.block.BlockFace blockFace = event.getBlockFace();
        
        // Calculate the location where the item frame should be placed
        org.bukkit.Location frameLocation = clickedBlock.getLocation().add(
            blockFace.getDirection().getX() * 0.5,
            blockFace.getDirection().getY() * 0.5,
            blockFace.getDirection().getZ() * 0.5
        );

        // Spawn invisible item frame
        ItemFrame itemFrame = (ItemFrame) clickedBlock.getWorld()
            .spawn(frameLocation.add(0.5, 0.5, 0.5), ItemFrame.class);
        
        itemFrame.setRotation(org.bukkit.Rotation.NONE);
        
        // Make the frame invisible
        itemFrame.setVisible(false);
        
        // Set the map in the frame
        MapView mapView = mapMeta.getMapView();
        ItemStack mapDisplay = new ItemStack(Material.FILLED_MAP);
        MapMeta displayMapMeta = (MapMeta) mapDisplay.getItemMeta();
        
        if (displayMapMeta != null) {
            displayMapMeta.setMapView(mapView);
            mapDisplay.setItemMeta(displayMapMeta);
        }
        
        itemFrame.setItem(mapDisplay);
        
        // Remove the map from player's inventory
        if (itemInHand.getAmount() > 1) {
            itemInHand.setAmount(itemInHand.getAmount() - 1);
        } else {
            player.getInventory().removeItem(itemInHand);
        }
        
        player.sendMessage("§a✓ Map placed successfully!");
    }
}

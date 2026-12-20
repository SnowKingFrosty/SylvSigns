package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.signs.StationSignPlacement;
import com.sylvsigns.signs.StyledSign;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class MapPlacementListener implements Listener {

    private final SylvSigns plugin;

    public MapPlacementListener(SylvSigns plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()
                || event.useInteractedBlock() == Event.Result.DENY) {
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

        int[] stationMaps = mapMeta.getPersistentDataContainer().get(
                StyledSign.placementKey(plugin), PersistentDataType.INTEGER_ARRAY);
        if (stationMaps != null) {
            try {
                if (stationMaps.length != StyledSign.TILE_COUNT) {
                    throw new IllegalArgumentException("Invalid station sign placement map");
                }
                List<MapView> maps = new ArrayList<>();
                for (int id : stationMaps) {
                    MapView view = Bukkit.getMap(id);
                    if (view == null) {
                        throw new IllegalArgumentException("Station sign map " + id + " is missing");
                    }
                    maps.add(view);
                }
                StationSignPlacement.place(maps, clickedBlock, event.getBlockFace());
                consumeOne(player, itemInHand);
                player.sendMessage("§aStation sign placed across three invisible item frames.");
            } catch (IllegalArgumentException e) {
                player.sendMessage("§cCannot place station sign: " + e.getMessage());
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to place station sign", e);
                player.sendMessage("§cStation sign placement failed; your map has not been consumed.");
            }
            return;
        }

        // Get the face that was clicked
        org.bukkit.block.BlockFace blockFace = event.getBlockFace();
        
        // Calculate the location where the item frame should be placed
        org.bukkit.Location frameLocation = clickedBlock.getRelative(blockFace).getLocation();

        // Spawn invisible item frame
        ItemFrame itemFrame = (ItemFrame) clickedBlock.getWorld()
            .spawn(frameLocation, ItemFrame.class, frame -> frame.setFacingDirection(blockFace, true));
        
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
        consumeOne(player, itemInHand);

        player.sendMessage("§a✓ Map placed successfully!");
    }

    private static void consumeOne(Player player, ItemStack itemInHand) {
        if (itemInHand.getAmount() > 1) {
            itemInHand.setAmount(itemInHand.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }
}

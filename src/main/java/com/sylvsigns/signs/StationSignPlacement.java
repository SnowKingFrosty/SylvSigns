package com.sylvsigns.signs;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Rotation;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

import java.util.ArrayList;
import java.util.List;

public final class StationSignPlacement {
    private StationSignPlacement() {
    }

    public static void place(List<MapView> maps, Block anchor, BlockFace face) {
        if (maps.size() != StyledSign.TILE_COUNT) {
            throw new IllegalArgumentException("Station signs require three maps");
        }
        List<Location> locations = new ArrayList<>();
        for (int tile = 0; tile < maps.size(); tile++) {
            int[] offset = tileOffset(face, tile);
            Block support = anchor.getRelative(offset[0], offset[1], offset[2]);
            Block destination = support.getRelative(face);
            if (!support.getType().isSolid() || !destination.isPassable()) {
                throw new IllegalArgumentException("All three tiles need solid backing and empty space in front");
            }
            Location center = destination.getLocation().add(0.5, 0.5, 0.5);
            if (destination.getWorld().getNearbyEntities(center, 0.5, 0.5, 0.5).stream()
                    .anyMatch(entity -> entity instanceof Hanging)) {
                throw new IllegalArgumentException("An item frame or painting already occupies the sign area");
            }
            locations.add(destination.getLocation());
        }
        List<ItemFrame> placed = new ArrayList<>();
        try {
            for (int tile = 0; tile < maps.size(); tile++) {
                ItemStack item = new ItemStack(Material.FILLED_MAP);
                MapMeta meta = (MapMeta) item.getItemMeta();
                meta.setMapView(maps.get(tile));
                item.setItemMeta(meta);
                Location location = locations.get(tile);
                placed.add(location.getWorld().spawn(location, ItemFrame.class, frame -> {
                    frame.setFacingDirection(face, true);
                    frame.setRotation(Rotation.NONE);
                    frame.setVisible(false);
                    frame.setCustomName(null);
                    frame.setCustomNameVisible(false);
                    frame.setItem(item);
                }));
            }
        } catch (RuntimeException e) {
            placed.forEach(ItemFrame::remove);
            throw e;
        }
    }

    static int[] tileOffset(BlockFace face, int tile) {
        return switch (face) {
            case NORTH -> new int[] {-tile, 0, 0};
            case SOUTH, UP -> new int[] {tile, 0, 0};
            case EAST -> new int[] {0, 0, -tile};
            case WEST -> new int[] {0, 0, tile};
            case DOWN -> new int[] {-tile, 0, 0};
            default -> throw new IllegalArgumentException("Unsupported station sign face: " + face);
        };
    }
}

package com.sylvsigns.signs;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StationSignPlacementTest {
    @Test
    void placesAllTilesFromTheClickedFaceInOrderOnEveryFace() {
        for (BlockFace face : new BlockFace[] {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST,
                BlockFace.WEST, BlockFace.UP, BlockFace.DOWN}) {
            Fixture fixture = new Fixture(face);
            List<Location> spawned = new ArrayList<>();
            List<ItemFrame> frames = new ArrayList<>();
            when(fixture.world.spawn(any(Location.class), eq(ItemFrame.class), anyConsumer()))
                    .thenAnswer(call -> {
                        spawned.add(call.getArgument(0));
                        ItemFrame frame = mock(ItemFrame.class);
                        Consumer<ItemFrame> init = call.getArgument(2);
                        init.accept(frame);
                        frames.add(frame);
                        return frame;
                    });
            try (var items = mockConstruction(ItemStack.class, (item, context) ->
                    when(item.getItemMeta()).thenReturn(mock(MapMeta.class)))) {
                StationSignPlacement.place(fixture.maps, fixture.anchor, face);
                assertEquals(3, spawned.size());
                for (int tile = 0; tile < 3; tile++) {
                    assertEquals(fixture.destinations.get(tile).getLocation(), spawned.get(tile));
                    verify(frames.get(tile)).setFacingDirection(face, true);
                    verify(frames.get(tile)).setVisible(false);
                    verify(frames.get(tile)).setCustomName(null);
                    verify(frames.get(tile)).setCustomNameVisible(false);
                    MapMeta meta = (MapMeta) items.constructed().get(tile).getItemMeta();
                    verify(meta).setMapView(fixture.maps.get(tile));
                    verify(frames.get(tile)).setItem(items.constructed().get(tile));
                    verify(fixture.supports.get(tile), never()).setType(any());
                }
            }
        }
    }

    @Test
    void rejectsObstructedTilesBeforeSpawningAnything() {
        Fixture fixture = new Fixture(BlockFace.NORTH);
        when(fixture.destinations.get(2).isPassable()).thenReturn(false);
        assertThrows(IllegalArgumentException.class,
                () -> StationSignPlacement.place(fixture.maps, fixture.anchor, BlockFace.NORTH));
        verify(fixture.world, never()).spawn(any(Location.class), eq(ItemFrame.class), anyConsumer());
    }

    @Test
    void rejectsMissingBackingAndExistingFramesWithoutModifyingTheWorld() {
        Fixture fixture = new Fixture(BlockFace.WEST);
        when(fixture.supports.get(1).getType()).thenReturn(Material.AIR);
        assertThrows(IllegalArgumentException.class,
                () -> StationSignPlacement.place(fixture.maps, fixture.anchor, BlockFace.WEST));
        when(fixture.supports.get(1).getType()).thenReturn(Material.STONE);
        when(fixture.world.getNearbyEntities(any(Location.class), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(List.of(mock(ItemFrame.class)));
        assertThrows(IllegalArgumentException.class,
                () -> StationSignPlacement.place(fixture.maps, fixture.anchor, BlockFace.WEST));
        verify(fixture.world, never()).spawn(any(Location.class), eq(ItemFrame.class), anyConsumer());
    }

    @Test
    void removesPreviouslyPlacedFramesIfSpawningFails() {
        Fixture fixture = new Fixture(BlockFace.SOUTH);
        ItemFrame first = mock(ItemFrame.class);
        when(fixture.world.spawn(any(Location.class), eq(ItemFrame.class), anyConsumer()))
                .thenReturn(first).thenThrow(new IllegalStateException("spawn failed"));
        try (var items = mockConstruction(ItemStack.class, (item, context) ->
                when(item.getItemMeta()).thenReturn(mock(MapMeta.class)))) {
            assertThrows(IllegalStateException.class,
                    () -> StationSignPlacement.place(fixture.maps, fixture.anchor, BlockFace.SOUTH));
            verify(first).remove();
        }
    }

    @Test
    void tilesExtendToTheViewersRightWithoutOffsettingTheAnchor() {
        assertArrayEquals(new int[] {-2, 0, 0}, StationSignPlacement.tileOffset(BlockFace.NORTH, 2));
        assertArrayEquals(new int[] {2, 0, 0}, StationSignPlacement.tileOffset(BlockFace.SOUTH, 2));
        assertArrayEquals(new int[] {0, 0, -2}, StationSignPlacement.tileOffset(BlockFace.EAST, 2));
        assertArrayEquals(new int[] {0, 0, 2}, StationSignPlacement.tileOffset(BlockFace.WEST, 2));
        assertArrayEquals(new int[] {2, 0, 0}, StationSignPlacement.tileOffset(BlockFace.UP, 2));
        assertArrayEquals(new int[] {-2, 0, 0}, StationSignPlacement.tileOffset(BlockFace.DOWN, 2));
        assertArrayEquals(new int[] {0, 0, 0}, StationSignPlacement.tileOffset(BlockFace.NORTH, 0));
        assertThrows(IllegalArgumentException.class,
                () -> StationSignPlacement.tileOffset(BlockFace.SELF, 0));
    }

    private static Consumer<ItemFrame> anyConsumer() {
        return any();
    }

    private static final class Fixture {
        final World world = mock(World.class);
        final Block anchor = mock(Block.class);
        final List<MapView> maps = List.of(mock(MapView.class), mock(MapView.class), mock(MapView.class));
        final List<Block> supports = new ArrayList<>();
        final List<Block> destinations = new ArrayList<>();

        Fixture(BlockFace face) {
            when(world.getNearbyEntities(any(Location.class), anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(List.of());
            for (int tile = 0; tile < 3; tile++) {
                int[] offset = StationSignPlacement.tileOffset(face, tile);
                Block support = mock(Block.class);
                Block destination = mock(Block.class);
                when(anchor.getRelative(offset[0], offset[1], offset[2])).thenReturn(support);
                when(support.getType()).thenReturn(Material.STONE);
                when(support.getRelative(face)).thenReturn(destination);
                when(destination.isPassable()).thenReturn(true);
                when(destination.getWorld()).thenReturn(world);
                when(destination.getLocation()).thenAnswer(call ->
                        new Location(world, 100 + offset[0] + face.getModX(),
                                60 + face.getModY(), 200 + offset[2] + face.getModZ()));
                supports.add(support);
                destinations.add(destination);
            }
        }
    }
}

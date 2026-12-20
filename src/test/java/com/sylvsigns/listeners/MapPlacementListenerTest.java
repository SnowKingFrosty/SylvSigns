package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.adboard.AdBoardManager;
import com.sylvsigns.signs.StationSignPlacement;
import com.sylvsigns.signs.StyledSign;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MapPlacementListenerTest {
    @Test
    void routesStationMapToClickedBlockAndConsumesExactlyOneItem() {
        Fixture fixture = new Fixture();
        when(fixture.item.getAmount()).thenReturn(2);
        try (var bukkit = mockStatic(Bukkit.class);
             var placement = mockStatic(StationSignPlacement.class)) {
            fixture.configureMaps(bukkit);
            fixture.listener.onPlayerInteract(fixture.event);
            placement.verify(() -> StationSignPlacement.place(fixture.maps, fixture.clicked, BlockFace.NORTH));
            verify(fixture.event).setCancelled(true);
            verify(fixture.item).setAmount(1);
            verify(fixture.player, never()).getLocation();
            verify(fixture.inventory, never()).removeItem(any(ItemStack.class));
        }
    }

    @Test
    void failedPlacementPreservesThePlacementMap() {
        Fixture fixture = new Fixture();
        try (var bukkit = mockStatic(Bukkit.class);
             var placement = mockStatic(StationSignPlacement.class)) {
            fixture.configureMaps(bukkit);
            placement.when(() -> StationSignPlacement.place(fixture.maps, fixture.clicked, BlockFace.NORTH))
                    .thenThrow(new IllegalArgumentException("blocked"));
            fixture.listener.onPlayerInteract(fixture.event);
            verify(fixture.item, never()).setAmount(anyInt());
            verify(fixture.inventory, never()).setItemInMainHand(any());
            verify(fixture.player).sendMessage("§cCannot place station sign: blocked");
        }
    }

    @Test
    void consumingLastPlacementMapDoesNotRemoveOtherMatchingInventoryItems() {
        Fixture fixture = new Fixture();
        when(fixture.item.getAmount()).thenReturn(1);
        try (var bukkit = mockStatic(Bukkit.class);
             var placement = mockStatic(StationSignPlacement.class)) {
            fixture.configureMaps(bukkit);
            fixture.listener.onPlayerInteract(fixture.event);
            verify(fixture.inventory).setItemInMainHand(null);
            verify(fixture.inventory, never()).removeItem(any(ItemStack.class));
        }
    }

    @Test
    void ignoresOffHandEventsAndDeniedBlockInteractions() {
        Fixture fixture = new Fixture();
        try (var placement = mockStatic(StationSignPlacement.class)) {
            when(fixture.event.getHand()).thenReturn(EquipmentSlot.OFF_HAND);
            fixture.listener.onPlayerInteract(fixture.event);
            when(fixture.event.getHand()).thenReturn(EquipmentSlot.HAND);
            when(fixture.event.useInteractedBlock()).thenReturn(Event.Result.DENY);
            fixture.listener.onPlayerInteract(fixture.event);
            placement.verifyNoInteractions();
            verify(fixture.event, never()).setCancelled(anyBoolean());
        }
    }

    private static final class Fixture {
        final SylvSigns plugin = mock(SylvSigns.class);
        final Player player = mock(Player.class);
        final PlayerInventory inventory = mock(PlayerInventory.class);
        final ItemStack item = mock(ItemStack.class);
        final MapMeta meta = mock(MapMeta.class);
        final Block clicked = mock(Block.class);
        final PlayerInteractEvent event = mock(PlayerInteractEvent.class);
        final List<MapView> maps = List.of(mock(MapView.class), mock(MapView.class), mock(MapView.class));
        final MapPlacementListener listener = new MapPlacementListener(plugin);

        Fixture() {
            when(plugin.getName()).thenReturn("SylvSigns");
            when(plugin.getAdBoardManager()).thenReturn(mock(AdBoardManager.class));
            when(event.getPlayer()).thenReturn(player);
            when(event.getHand()).thenReturn(EquipmentSlot.HAND);
            when(event.getAction()).thenReturn(Action.RIGHT_CLICK_BLOCK);
            when(event.hasBlock()).thenReturn(true);
            when(event.getClickedBlock()).thenReturn(clicked);
            when(event.getBlockFace()).thenReturn(BlockFace.NORTH);
            when(player.getInventory()).thenReturn(inventory);
            when(inventory.getItemInMainHand()).thenReturn(item);
            when(item.getType()).thenReturn(Material.FILLED_MAP);
            when(item.getItemMeta()).thenReturn(meta);
            when(meta.hasMapView()).thenReturn(true);
            when(meta.getMapView()).thenReturn(maps.get(0));
            PersistentDataContainer data = mock(PersistentDataContainer.class);
            when(meta.getPersistentDataContainer()).thenReturn(data);
            when(data.get(StyledSign.placementKey(plugin), PersistentDataType.INTEGER_ARRAY))
                    .thenReturn(new int[] {100, 101, 102});
        }

        void configureMaps(org.mockito.MockedStatic<Bukkit> bukkit) {
            for (int tile = 0; tile < maps.size(); tile++) {
                int id = 100 + tile;
                MapView view = maps.get(tile);
                bukkit.when(() -> Bukkit.getMap(id)).thenReturn(view);
            }
        }
    }
}

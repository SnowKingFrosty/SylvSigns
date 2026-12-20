package com.sylvsigns.signs;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StationSignManagerTest {
    @TempDir
    Path dataFolder;

    @Test
    void restoresExactArtworkAndMapIdsAndRetrievesByNameAfterRestart() throws Exception {
        SylvSigns plugin = plugin();
        Files.createDirectories(dataFolder.resolve("logos"));
        BufferedImage logo = new BufferedImage(24, 24, BufferedImage.TYPE_INT_RGB);
        var graphics = logo.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, 24, 24);
        graphics.dispose();
        Path logoFile = dataFolder.resolve("logos").resolve("logo.png");
        ImageIO.write(logo, "png", logoFile.toFile());
        Player player = mock(Player.class);
        World world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        MapView[] original = maps();
        MapView[] restored = maps();
        MapMeta meta = mock(MapMeta.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        StationSignManager first = new StationSignManager(plugin);
        first.loadAll();
        when(plugin.getStationSignManager()).thenReturn(first);
        StyledSign sign = new StyledSign("Central", "Central Station", SignStyle.METRO, plugin);
        BufferedImage expected = sign.createSignTexture();

        try (var bukkit = mockStatic(Bukkit.class);
             var items = mockConstruction(ItemStack.class, (item, context) ->
                     when(item.getItemMeta()).thenReturn(meta))) {
            bukkit.when(() -> Bukkit.createMap(world)).thenReturn(original[0], original[1], original[2]);
            sign.create(player);
            assertTrue(Files.exists(dataFolder.resolve("station-signs").resolve("40.yml")));
            assertThrows(IllegalArgumentException.class, () -> first.ensureNameAvailable("CENTRAL"));
            Files.delete(logoFile);
            bukkit.clearInvocations();
            for (int tile = 0; tile < restored.length; tile++) {
                int id = 40 + tile;
                MapView view = restored[tile];
                bukkit.when(() -> Bukkit.getMap(id)).thenReturn(view);
            }
            StationSignManager restarted = new StationSignManager(plugin);
            restarted.loadAll();
            clearInvocations(meta, data);
            assertNotNull(restarted.getPlacementItem("cEnTrAl"));
            verify(meta).setMapView(restored[0]);
            verify(meta).setDisplayName("Central");
            verify(data).set(StyledSign.placementKey(plugin), PersistentDataType.INTEGER_ARRAY,
                    new int[] {40, 41, 42});
            bukkit.verify(() -> Bukkit.createMap(any(World.class)), never());
            for (int tile = 0; tile < restored.length; tile++) {
                var renderer = org.mockito.ArgumentCaptor.forClass(MapRenderer.class);
                verify(restored[tile]).addRenderer(renderer.capture());
                MapCanvas canvas = mock(MapCanvas.class);
                renderer.getValue().render(restored[tile], canvas, player);
                var image = org.mockito.ArgumentCaptor.forClass(java.awt.Image.class);
                verify(canvas).drawImage(eq(0), eq(0), image.capture());
                BufferedImage actual = (BufferedImage) image.getValue();
                for (int y = 0; y < 128; y++) {
                    for (int x = 0; x < 128; x++) {
                        assertEquals(expected.getRGB(tile * 128 + x, y), actual.getRGB(x, y));
                    }
                }
            }
            assertEquals(Color.RED.getRGB(), expected.getRGB(332, 64));
            assertNull(restarted.getPlacementItem("missing"));
        }
    }

    @Test
    void failedDiskSaveDoesNotRegisterOrGiveAnUnsavedSign() throws Exception {
        SylvSigns plugin = plugin();
        StationSignManager manager = new StationSignManager(plugin);
        manager.loadAll();
        when(plugin.getStationSignManager()).thenReturn(manager);
        Files.delete(dataFolder.resolve("station-signs"));
        Files.writeString(dataFolder.resolve("station-signs"), "not a directory");
        Player player = mock(Player.class);
        World world = mock(World.class);
        when(player.getWorld()).thenReturn(world);
        MapView[] maps = maps();
        try (var bukkit = mockStatic(Bukkit.class);
             var items = mockConstruction(ItemStack.class)) {
            bukkit.when(() -> Bukkit.createMap(world)).thenReturn(maps[0], maps[1], maps[2]);
            assertThrows(IOException.class,
                    () -> new StyledSign("Central", "Central", SignStyle.SNR, plugin).create(player));
            assertNull(manager.getPlacementItem("Central"));
            assertTrue(items.constructed().isEmpty());
        }
    }

    @Test
    void reportsCorruptSavesWithoutDeletingThemOrRegisteringInvalidSigns() throws Exception {
        SylvSigns plugin = plugin();
        Files.createDirectories(dataFolder.resolve("station-signs"));
        Path file = dataFolder.resolve("station-signs").resolve("40.yml");
        Files.writeString(file, "name: Central\nmaps: [40]\nartwork: invalid\n");
        StationSignManager manager = new StationSignManager(plugin);
        manager.loadAll();
        verify(plugin.getLogger()).log(eq(Level.SEVERE), contains("40.yml"), any(Throwable.class));
        assertNull(manager.getPlacementItem("Central"));
        assertTrue(Files.exists(file));
    }

    @Test
    void missingMapReportsFailureWithoutAllocatingNewIdsOrPartiallyReplacingRenderers() throws Exception {
        SylvSigns plugin = plugin();
        StationSignManager manager = new StationSignManager(plugin);
        manager.loadAll();
        MapView[] maps = maps();
        manager.save("Central", "Central", SignStyle.SNR,
                new BufferedImage(384, 128, BufferedImage.TYPE_INT_RGB), java.util.List.of(maps));
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getMap(40)).thenReturn(maps[0]);
            bukkit.when(() -> Bukkit.getMap(41)).thenReturn(null);
            bukkit.when(() -> Bukkit.getMap(42)).thenReturn(maps[2]);
            StationSignManager restarted = new StationSignManager(plugin);
            restarted.loadAll();
            assertNull(restarted.getPlacementItem("Central"));
            verify(plugin.getLogger()).log(eq(Level.SEVERE), contains("40.yml"), any(Throwable.class));
            bukkit.verify(() -> Bukkit.createMap(any(World.class)), never());
            for (MapView view : maps) {
                verify(view, never()).addRenderer(any(MapRenderer.class));
            }
        }
    }

    private SylvSigns plugin() {
        SylvSigns plugin = mock(SylvSigns.class);
        when(plugin.getName()).thenReturn("SylvSigns");
        when(plugin.getDataFolder()).thenReturn(dataFolder.toFile());
        when(plugin.getLogger()).thenReturn(mock(Logger.class));
        return plugin;
    }

    private static MapView[] maps() {
        MapView[] maps = new MapView[3];
        for (int tile = 0; tile < maps.length; tile++) {
            maps[tile] = mock(MapView.class);
            when(maps[tile].getId()).thenReturn(40 + tile);
            when(maps[tile].getRenderers()).thenReturn(new ArrayList<>());
        }
        return maps;
    }
}

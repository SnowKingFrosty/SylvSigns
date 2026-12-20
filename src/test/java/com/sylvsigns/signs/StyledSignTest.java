package com.sylvsigns.signs;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Font;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class StyledSignTest {
    @TempDir
    Path dataFolder;

    @Test
    void createsThreeFullResolutionTilesWithoutAccessingPlayerPositionOrPlacingBlocks() throws Exception {
        SylvSigns plugin = mock(SylvSigns.class);
        when(plugin.getName()).thenReturn("SylvSigns");
        when(plugin.getDataFolder()).thenReturn(dataFolder.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        StationSignManager manager = new StationSignManager(plugin);
        manager.loadAll();
        when(plugin.getStationSignManager()).thenReturn(manager);
        World world = mock(World.class);
        Player player = mock(Player.class);
        when(player.getWorld()).thenReturn(world);
        MapView[] views = new MapView[3];
        for (int i = 0; i < views.length; i++) {
            views[i] = mock(MapView.class);
            when(views[i].getId()).thenReturn(100 + i);
            when(views[i].getRenderers()).thenReturn(new ArrayList<>());
        }
        MapMeta meta = mock(MapMeta.class);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        try (var bukkit = mockStatic(Bukkit.class);
             var items = mockConstruction(ItemStack.class, (item, context) ->
                     when(item.getItemMeta()).thenReturn(meta))) {
            bukkit.when(() -> Bukkit.createMap(world)).thenReturn(views[0], views[1], views[2]);
            StyledSign sign = new StyledSign("station", "Central Station", SignStyle.SNR, plugin);
            BufferedImage expected = sign.createSignTexture();
            assertEquals(384, expected.getWidth());
            assertEquals(128, expected.getHeight());
            sign.create(player);
            verify(meta).setMapView(views[0]);
            verify(data).set(StyledSign.placementKey(plugin), PersistentDataType.INTEGER_ARRAY,
                    new int[] {100, 101, 102});
            for (int tile = 0; tile < views.length; tile++) {
                var renderer = org.mockito.ArgumentCaptor.forClass(org.bukkit.map.MapRenderer.class);
                verify(views[tile]).addRenderer(renderer.capture());
                MapCanvas canvas = mock(MapCanvas.class);
                renderer.getValue().render(views[tile], canvas, player);
                var image = org.mockito.ArgumentCaptor.forClass(java.awt.Image.class);
                verify(canvas).drawImage(eq(0), eq(0), image.capture());
                BufferedImage actual = (BufferedImage) image.getValue();
                assertEquals(128, actual.getWidth());
                assertEquals(128, actual.getHeight());
                for (int y = 0; y < 128; y++) {
                    for (int x = 0; x < 128; x++) {
                        assertEquals(expected.getRGB(tile * 128 + x, y), actual.getRGB(x, y));
                    }
                }
            }
            verify(player, never()).getLocation();
            verifyNoInteractions(world);
        }
    }

    @Test
    void scalesLongStationNamesIntoTheSpaceBeforeTheLogo() {
        BufferedImage image = new BufferedImage(384, 128, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        try {
            String text = "A Very Long Central Station Interchange Name";
            Font font = StyledSign.fitFont(graphics, text, new Font(Font.SANS_SERIF, Font.BOLD, 48), 268);
            assertTrue(font.getSize2D() < 48);
            assertTrue(graphics.getFontMetrics(font).stringWidth(text) <= 268);
            String extreme = "Station".repeat(200);
            Font fitted = StyledSign.fitFont(graphics, extreme, font, 268);
            assertTrue(graphics.getFontMetrics(fitted).stringWidth(extreme) <= 268);
        } finally {
            graphics.dispose();
        }
    }

    @Test
    void logoBorderHasRoundedCornersAndStraightSquareEdges() throws Exception {
        SylvSigns plugin = mock(SylvSigns.class);
        when(plugin.getDataFolder()).thenReturn(dataFolder.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        BufferedImage image = new StyledSign("station", "", SignStyle.SNR, plugin).createSignTexture();
        for (int x : new int[] {292, 371}) {
            for (int y : new int[] {24, 103}) {
                assertEquals(SignStyle.SNR.getBackgroundColorRGB(), image.getRGB(x, y));
            }
        }
        assertEquals(Color.WHITE.getRGB(), image.getRGB(332, 24));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(332, 103));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(292, 64));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(371, 64));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(296, 28));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(367, 99));
        assertEquals(SignStyle.SNR.getBackgroundColorRGB(), image.getRGB(291, 24));
        assertEquals(SignStyle.SNR.getBackgroundColorRGB(), image.getRGB(372, 103));
    }
}

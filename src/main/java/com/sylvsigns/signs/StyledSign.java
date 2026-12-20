package com.sylvsigns.signs;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.utils.ImageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class StyledSign {

    public static final int TILE_SIZE = 128;
    public static final int TILE_COUNT = 3;
    private static final int LOGO_SIZE = 80;
    private static final int PADDING = 12;

    private final String signName;
    private final String text;
    private final SignStyle style;
    private final SylvSigns plugin;

    public StyledSign(String signName, String text, SignStyle style, SylvSigns plugin) {
        this.signName = signName;
        this.text = text;
        this.style = style;
        this.plugin = plugin;
    }

    public ItemStack create(Player player) throws Exception {
        BufferedImage image = createSignTexture();
        int[] mapIds = new int[TILE_COUNT];
        MapView first = null;
        for (int tile = 0; tile < TILE_COUNT; tile++) {
            MapView view = createMapViewForSign(player,
                    image.getSubimage(tile * TILE_SIZE, 0, TILE_SIZE, TILE_SIZE));
            mapIds[tile] = view.getId();
            if (first == null) {
                first = view;
            }
        }
        ItemStack item = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) item.getItemMeta();
        meta.setMapView(first);
        meta.setDisplayName(signName);
        meta.getPersistentDataContainer().set(placementKey(plugin), PersistentDataType.INTEGER_ARRAY, mapIds);
        item.setItemMeta(meta);
        return item;
    }

    public static NamespacedKey placementKey(SylvSigns plugin) {
        return new NamespacedKey(plugin, "station-sign-maps");
    }

    BufferedImage createSignTexture() throws Exception {
        int totalWidth = TILE_SIZE * TILE_COUNT;
        int height = TILE_SIZE;
        
        BufferedImage image = new BufferedImage(totalWidth, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setColor(style.getBackgroundColor());
            g2d.fillRect(0, 0, totalWidth, height);
            drawLogo(g2d, totalWidth, height);
            drawText(g2d, totalWidth, height);
        } finally {
            g2d.dispose();
        }
        return image;
    }

    private void drawText(Graphics2D g2d, int width, int height) {
        Font font = new Font("Bahnschrift", Font.BOLD, 48);
        int availableWidth = width - LOGO_SIZE - PADDING * 3;
        font = fitFont(g2d, text, font, availableWidth);
        g2d.setFont(font);
        g2d.setColor(Color.WHITE);

        FontMetrics fm = g2d.getFontMetrics();
        
        // Center text vertically
        int y = (height - fm.getHeight()) / 2 + fm.getAscent();
        
        // Center text horizontally, accounting for logo
        int textWidth = fm.stringWidth(text);
        int x = PADDING + (availableWidth - textWidth) / 2;
        
        g2d.drawString(text, x, y);
    }

    static Font fitFont(Graphics2D graphics, String text, Font font, int availableWidth) {
        while (graphics.getFontMetrics(font).stringWidth(text) > availableWidth && font.getSize2D() > 1) {
            font = font.deriveFont(Math.max(1f, font.getSize2D() - 1f));
        }
        if (graphics.getFontMetrics(font).stringWidth(text) > availableWidth) {
            font = font.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(
                    availableWidth / (double) graphics.getFontMetrics(font).stringWidth(text), 1));
        }
        return font;
    }

    private void drawLogo(Graphics2D g2d, int width, int height) throws Exception {
        File logosFolder = new File(plugin.getDataFolder(), "logos");
        File logoFile = new File(logosFolder, "logo.png");

        // Draw white circle background
        g2d.setColor(Color.WHITE);
        int circleX = width - LOGO_SIZE - PADDING;
        int circleY = (height - LOGO_SIZE) / 2;
        g2d.fillOval(circleX, circleY, LOGO_SIZE, LOGO_SIZE);

        // Try to draw the logo image
        if (logoFile.exists()) {
            try {
                BufferedImage logoImage = ImageUtils.loadImage(logoFile);
                if (logoImage != null) {
                    BufferedImage scaledLogo = ImageUtils.scaleImagePreserveAspect(logoImage, LOGO_SIZE - 8, LOGO_SIZE - 8);
                    g2d.drawImage(scaledLogo, circleX + (LOGO_SIZE - scaledLogo.getWidth()) / 2,
                            circleY + (LOGO_SIZE - scaledLogo.getHeight()) / 2, null);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not load logo image: " + e.getMessage());
            }
        } else {
            plugin.getLogger().info("Logo file not found at: " + logoFile.getAbsolutePath());
        }
    }

    private MapView createMapViewForSign(Player player, BufferedImage image) {
        MapView mapView = Bukkit.createMap(player.getWorld());
        mapView.getRenderers().forEach(mapView::removeRenderer);
        mapView.setTrackingPosition(false);
        mapView.setUnlimitedTracking(false);

        mapView.addRenderer(new MapRenderer() {
            @Override
            public void render(MapView map, MapCanvas canvas, Player player) {
                canvas.drawImage(0, 0, image);
            }
        });

        return mapView;
    }
}

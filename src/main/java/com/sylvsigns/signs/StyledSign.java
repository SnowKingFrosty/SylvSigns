package com.sylvsigns.signs;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.utils.ImageUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class StyledSign {

    private static final int SIGN_WIDTH = 42;      // Pixels per sign block
    private static final int SIGN_HEIGHT = 32;     // Pixels per sign block
    private static final int LOGO_SIZE = 20;
    private static final int PADDING = 3;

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

    public MapView create(Player player) throws Exception {
        Location location = player.getLocation();
        
        // Get the direction the player is facing
        float yaw = location.getYaw();
        BlockFace facing = yawToBlockFace(yaw);
        
        // Calculate start location for 3-block wide sign
        Location startLoc = getStartLocation(location, facing);
        
        // Create the full image for the 3-block sign
        BufferedImage fullSignImage = createSignTexture();
        
        // Create a single map view for the entire sign
        MapView mapView = createMapViewForSign(fullSignImage);
        
        // Create 3 sign blocks, each showing a portion of the full image
        for (int i = 0; i < 3; i++) {
            Location signLoc = startLoc.clone();
            
            // Offset based on facing direction
            if (facing == BlockFace.NORTH || facing == BlockFace.SOUTH) {
                signLoc.add(i, 0, 0);
            } else {
                signLoc.add(0, 0, i);
            }
            
            // Clear the block and place sign
            Block block = signLoc.getBlock();
            block.setType(Material.OAK_SIGN);
            
            // Set sign facing direction
            Sign sign = (Sign) block.getState();
            if (sign.getBlockData() instanceof Directional directional) {
                directional.setFacing(facing);
                sign.setBlockData(directional);
            }
            
            sign.update();
        }
        
        player.sendMessage("§a✓ Sign '" + signName + "' created with 3 blocks wide display!");
        return mapView;
    }

    private Location getStartLocation(Location location, BlockFace facing) {
        Location start = location.clone();
        start.add(0, 1, 0); // Place sign above player's eye level
        
        // Adjust start position based on facing direction
        if (facing == BlockFace.NORTH) {
            start.add(-1, 0, 0);
        } else if (facing == BlockFace.SOUTH) {
            start.add(1, 0, 0);
        } else if (facing == BlockFace.EAST) {
            start.add(0, 0, -1);
        } else if (facing == BlockFace.WEST) {
            start.add(0, 0, 1);
        }
        
        return start;
    }

    private BlockFace yawToBlockFace(float yaw) {
        // Normalize yaw to 0-360
        float normalizedYaw = (yaw % 360 + 360) % 360;
        
        if (normalizedYaw >= 315 || normalizedYaw < 45) return BlockFace.SOUTH;
        if (normalizedYaw >= 45 && normalizedYaw < 135) return BlockFace.WEST;
        if (normalizedYaw >= 135 && normalizedYaw < 225) return BlockFace.NORTH;
        return BlockFace.EAST;
    }

    private BufferedImage createSignTexture() throws Exception {
        int totalWidth = SIGN_WIDTH * 3;
        int height = SIGN_HEIGHT;
        
        BufferedImage image = new BufferedImage(totalWidth, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        // Anti-aliasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Draw background
        g2d.setColor(style.getBackgroundColor());
        g2d.fillRect(0, 0, totalWidth, height);

        // Draw logo in top right corner
        drawLogo(g2d, totalWidth, height);

        // Draw text across all blocks
        drawText(g2d, totalWidth, height);

        g2d.dispose();
        return image;
    }

    private void drawText(Graphics2D g2d, int width, int height) {
        // Set font to Bahnschrift if available
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, 12);
        
        try {
            font = new Font("Bahnschrift", Font.BOLD, 12);
        } catch (Exception e) {
            plugin.getLogger().warning("Bahnschrift font not available, using default");
        }

        g2d.setFont(font);
        g2d.setColor(Color.WHITE);

        FontMetrics fm = g2d.getFontMetrics();
        
        // Center text vertically
        int y = (height - fm.getHeight()) / 2 + fm.getAscent();
        
        // Center text horizontally, accounting for logo
        int textWidth = fm.stringWidth(text);
        int x = (width - textWidth - (LOGO_SIZE + PADDING * 2)) / 2;
        
        // Ensure text is not off-screen
        x = Math.max(x, PADDING);
        
        g2d.drawString(text, x, y);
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
                    BufferedImage scaledLogo = ImageUtils.scaleImage(logoImage, LOGO_SIZE - 2, LOGO_SIZE - 2);
                    g2d.drawImage(scaledLogo, circleX + 1, circleY + 1, null);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Could not load logo image: " + e.getMessage());
            }
        } else {
            plugin.getLogger().info("Logo file not found at: " + logoFile.getAbsolutePath());
        }
    }

    private MapView createMapViewForSign(BufferedImage image) {
        // Create a new map with the default world
        MapView mapView = org.bukkit.Bukkit.createMap(org.bukkit.Bukkit.getWorlds().get(0));
        mapView.getRenderers().clear();

        mapView.addRenderer(new MapRenderer() {
            @Override
            public void render(MapView map, MapCanvas canvas, Player player) {
                canvas.drawImage(0, 0, image);
            }
        });

        return mapView;
    }
}

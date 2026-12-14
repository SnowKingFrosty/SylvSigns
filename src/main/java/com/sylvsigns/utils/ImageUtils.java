package com.sylvsigns.utils;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class ImageUtils {

    /**
     * Load an image from a file
     */
    public static BufferedImage loadImage(File file) throws Exception {
        return ImageIO.read(file);
    }

    /**
     * Scale an image to specified width and height
     */
    public static BufferedImage scaleImage(BufferedImage original, int width, int height) {
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = scaled.createGraphics();
        g2d.drawImage(original, 0, 0, width, height, null);
        g2d.dispose();
        return scaled;
    }

    /**
     * Scale an image maintaining aspect ratio
     */
    public static BufferedImage scaleImagePreserveAspect(BufferedImage original, int maxWidth, int maxHeight) {
        int origWidth = original.getWidth();
        int origHeight = original.getHeight();
        
        double scaleW = (double) maxWidth / origWidth;
        double scaleH = (double) maxHeight / origHeight;
        double scale = Math.min(scaleW, scaleH);
        
        int newWidth = (int) (origWidth * scale);
        int newHeight = (int) (origHeight * scale);
        
        return scaleImage(original, newWidth, newHeight);
    }
}

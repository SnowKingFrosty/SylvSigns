package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.utils.ImageUtils;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Produces the full-board scrolling frame shared by every tile renderer of a board. */
public class AdBoardRenderer {
    public static final int TILE = 128;
    private static final long TRANSITION_MS = 1500;
    private static final long STEP_MS = 100;

    private final SylvSigns plugin;
    private final AdBoard board;
    private final Map<String, BufferedImage> slideCache = new HashMap<>();
    private int cachedVersion = -1;
    private long cachedKey = Long.MIN_VALUE;
    private BufferedImage cachedFrame;

    public AdBoardRenderer(SylvSigns plugin, AdBoard board) {
        this.plugin = plugin;
        this.board = board;
    }

    public AdBoard getBoard() {
        return board;
    }

    public synchronized BufferedImage getFrame(long now) {
        int w = board.getWidth() * TILE;
        int h = board.getHeight() * TILE;
        var slides = board.getSlides();

        if (board.getVersion() != cachedVersion) {
            slideCache.clear();
            cachedFrame = null;
            cachedVersion = board.getVersion();
        }

        int count = slides.size();
        int current = 0;
        int next = 0;
        double progress = 0;
        long key;

        if (count > 1) {
            long total = 0;
            for (AdSlide s : slides) {
                total += s.getSeconds() * 1000L + TRANSITION_MS;
            }
            long t = now % total;
            for (int i = 0; i < count; i++) {
                long hold = slides.get(i).getSeconds() * 1000L;
                if (t < hold) {
                    current = i;
                    break;
                }
                t -= hold;
                if (t < TRANSITION_MS) {
                    current = i;
                    next = (i + 1) % count;
                    progress = (double) (t / STEP_MS * STEP_MS) / TRANSITION_MS;
                    break;
                }
                t -= TRANSITION_MS;
                current = (i + 1) % count;
            }
            if (progress == 0) {
                next = current;
            }
            key = ((long) current << 40) | ((long) next << 20) | (long) (progress * 1000);
        } else {
            key = 0;
        }

        if (cachedFrame != null && key == cachedKey) {
            return cachedFrame;
        }

        BufferedImage frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        if (count == 0) {
            drawPlaceholder(g, w, h);
        } else {
            int offset = (int) Math.round(ease(progress) * w);
            g.drawImage(slideImage(slides.get(current), w, h), -offset, 0, null);
            if (offset > 0) {
                g.drawImage(slideImage(slides.get(next), w, h), w - offset, 0, null);
            }
        }
        g.dispose();

        cachedFrame = frame;
        cachedKey = key;
        return frame;
    }

    private static double ease(double p) {
        return p * p * (3 - 2 * p);
    }

    private BufferedImage slideImage(AdSlide slide, int w, int h) {
        BufferedImage cached = slideCache.get(slide.getFile());
        if (cached != null) {
            return cached;
        }
        BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        File file = new File(plugin.getAdBoardManager().getAdsFolder(), slide.getFile());
        try {
            BufferedImage src = ImageUtils.loadImage(file);
            if (src == null) {
                throw new IllegalStateException("unsupported image");
            }
            BufferedImage scaled = ImageUtils.scaleImagePreserveAspect(src, w, h);
            g.drawImage(scaled, (w - scaled.getWidth()) / 2, (h - scaled.getHeight()) / 2, null);
        } catch (Exception e) {
            drawMessage(g, w, h, "Missing: " + slide.getFile());
        }
        g.dispose();
        slideCache.put(slide.getFile(), canvas);
        return canvas;
    }

    private void drawPlaceholder(Graphics2D g, int w, int h) {
        drawMessage(g, w, h, "No ads - use /sylvboard adboard editor");
    }

    private void drawMessage(Graphics2D g, int w, int h, String text) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, Math.max(2, (w - fm.stringWidth(text)) / 2), h / 2);
    }
}

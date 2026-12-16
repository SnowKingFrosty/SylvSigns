package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.utils.ImageUtils;
import org.bukkit.map.MapPalette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the slideshow of one ad board and produces the full-board frame (in map palette bytes) shared by
 * every tile renderer. {@link #tick(long)} advances the show: each slide is held for the number of seconds
 * set in the editor, then slides out to the left while the next one scrolls in.
 */
public class AdBoardRenderer {
    public static final int TILE = 128;
    private static final long TRANSITION_MS = 1500;
    @SuppressWarnings({"deprecation", "removal"})
    private static final byte BLANK = MapPalette.matchColor(Color.BLACK);

    private final SylvSigns plugin;
    private final AdBoard board;
    private final int width;
    private final int height;
    private final Map<String, byte[]> slideCache = new HashMap<>();

    private int cachedVersion = -1;
    private int current = 0;
    private int next = 0;
    private boolean scrolling = false;
    private long phaseStart = 0;
    private long frameKey = Long.MIN_VALUE;
    private byte[] frame;

    public AdBoardRenderer(SylvSigns plugin, AdBoard board) {
        this.plugin = plugin;
        this.board = board;
        this.width = board.getWidth() * TILE;
        this.height = board.getHeight() * TILE;
    }

    public AdBoard getBoard() {
        return board;
    }

    public int getStride() {
        return width;
    }

    /** Advances the slideshow. Returns true when the visible frame changed and viewers need an update. */
    public synchronized boolean tick(long now) {
        List<AdSlide> slides = board.getSlides();
        int count = slides.size();

        if (board.getVersion() != cachedVersion) {
            // Slides were edited: drop stale images and restart the hold timer on a valid slide.
            cachedVersion = board.getVersion();
            slideCache.keySet().removeIf(file -> slides.stream().noneMatch(s -> s.getFile().equals(file)));
            if (current >= count) {
                current = 0;
            }
            scrolling = false;
            next = current;
            phaseStart = now;
            frameKey = Long.MIN_VALUE;
        }

        int offset = 0;
        if (count > 1) {
            if (!scrolling) {
                if (now - phaseStart >= slides.get(current).getSeconds() * 1000L) {
                    scrolling = true;
                    next = (current + 1) % count;
                    phaseStart = now;
                }
            }
            if (scrolling) {
                double progress = Math.min(1.0, (now - phaseStart) / (double) TRANSITION_MS);
                if (progress >= 1.0) {
                    current = next;
                    scrolling = false;
                    phaseStart = now;
                } else {
                    offset = (int) Math.round(ease(progress) * width);
                }
            }
        } else {
            current = 0;
            next = 0;
            scrolling = false;
        }

        long key = ((long) count << 48) | ((long) current << 32) | ((long) next << 16) | offset;
        if (frame != null && key == frameKey) {
            return false;
        }
        frame = compose(slides, offset);
        frameKey = key;
        return true;
    }

    /** The latest composed frame as map palette bytes, row-major with {@link #getStride()} bytes per row. */
    public synchronized byte[] getFrame() {
        if (frame == null) {
            tick(System.currentTimeMillis());
        }
        return frame;
    }

    /** Loads and converts every slide image ahead of time; safe to call off the main thread. */
    public synchronized void prewarm() {
        for (AdSlide slide : board.getSlides()) {
            slideBytes(slide);
        }
    }

    private byte[] compose(List<AdSlide> slides, int offset) {
        byte[] out = new byte[width * height];
        if (slides.isEmpty()) {
            java.util.Arrays.fill(out, BLANK);
            return out;
        }
        byte[] cur = slideBytes(slides.get(Math.min(current, slides.size() - 1)));
        if (offset <= 0) {
            System.arraycopy(cur, 0, out, 0, out.length);
            return out;
        }
        byte[] nxt = slideBytes(slides.get(Math.min(next, slides.size() - 1)));
        int remain = width - offset;
        for (int y = 0; y < height; y++) {
            int row = y * width;
            System.arraycopy(cur, row + offset, out, row, remain);
            System.arraycopy(nxt, row, out, row + remain, offset);
        }
        return out;
    }

    private static double ease(double p) {
        return p * p * (3 - 2 * p);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private byte[] slideBytes(AdSlide slide) {
        byte[] cached = slideCache.get(slide.getFile());
        if (cached != null) {
            return cached;
        }
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        File file = new File(plugin.getAdBoardManager().getAdsFolder(), slide.getFile());
        try {
            BufferedImage src = ImageUtils.loadImage(file);
            if (src == null) {
                throw new IllegalStateException("unsupported image");
            }
            BufferedImage scaled = ImageUtils.scaleImagePreserveAspect(src, width, height);
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, width, height);
            g.drawImage(scaled, (width - scaled.getWidth()) / 2, (height - scaled.getHeight()) / 2, null);
        } catch (Exception e) {
            drawMessage(g, "Missing: " + slide.getFile());
        }
        g.dispose();
        byte[] bytes = MapPalette.imageToBytes(canvas);
        slideCache.put(slide.getFile(), bytes);
        return bytes;
    }

    private void drawMessage(Graphics2D g, String text) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        g.setColor(Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, Math.max(2, (width - fm.stringWidth(text)) / 2), height / 2);
    }
}

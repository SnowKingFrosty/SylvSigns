package com.sylvsigns.adboard;

import org.bukkit.map.MapPalette;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Runs exclusively on the advertisement preparation worker. */
final class AdBoardAnimationBuilder {
    private static final int TRANSITION_MS = 1500;
    private final int columns;
    private final int width;
    private final int height;
    private final int fps;
    private final long limit;
    private long bytes;
    private final Map<byte[], Boolean> retained = new IdentityHashMap<>();
    private final Map<ByteBuffer, byte[]> tilesByPixels = new HashMap<>();

    AdBoardAnimationBuilder(int columns, int rows, int fps, long limit) {
        this.columns = columns;
        this.width = Math.multiplyExact(columns, AdBoardRenderer.TILE);
        this.height = Math.multiplyExact(rows, AdBoardRenderer.TILE);
        this.fps = fps;
        this.limit = limit;
        // Bound transient decode, resize, palette and composition buffers as well as retained frames.
        reserve(Math.multiplyExact((long) width * height, 32));
    }

    AdBoardAnimation build(File folder, List<AdSlide> slides) throws IOException {
        Map<String, byte[]> images = new HashMap<>();
        for (AdSlide slide : slides) {
            if (!images.containsKey(slide.getFile())) {
                byte[] pixels = loadImage(new File(folder, slide.getFile()));
                retain(pixels);
                images.put(slide.getFile(), pixels);
            }
        }
        return build(slides, slides.stream().map(slide -> images.get(slide.getFile())).toList());
    }

    AdBoardAnimation build(List<AdSlide> slides, List<byte[]> images) {
        List<List<byte[]>> tiles = new ArrayList<>();
        List<Long> times = new ArrayList<>();
        byte[] scratch = new byte[Math.multiplyExact(width, height)];
        long time = 0;
        if (slides.isEmpty()) {
            Arrays.fill(scratch, AdBoardRenderer.BLANK);
            append(tiles, times, scratch, time);
        }
        for (int i = 0; i < slides.size(); i++) {
            byte[] current = images.get(i);
            append(tiles, times, current, time);
            time += slides.get(i).getSeconds() * 1000L;
            if (slides.size() > 1) {
                byte[] next = images.get((i + 1) % images.size());
                int steps = Math.max(1, TRANSITION_MS * fps / 1000);
                int previousOffset = 0;
                for (int step = 1; step < steps; step++) {
                    int offset = AdBoardTransition.offset(step / (double) steps, height);
                    if (offset == previousOffset || offset == height) {
                        continue;
                    }
                    AdBoardTransition.scrollUp(current, next, scratch, width, height, offset);
                    append(tiles, times, scratch, time + (long) step * TRANSITION_MS / steps);
                    previousOffset = offset;
                }
                time += TRANSITION_MS;
            }
        }
        List<AdBoardAnimation.Frame> frames = new ArrayList<>();
        for (int i = 0; i < tiles.size(); i++) {
            List<byte[]> previous = tiles.get(Math.floorMod(i - 1, tiles.size()));
            List<AdBoardAnimation.Tile> frameTiles = new ArrayList<>();
            for (int tile = 0; tile < tiles.get(i).size(); tile++) {
                byte[] pixels = tiles.get(i).get(tile);
                AdBoardFrame.Patch full = AdBoardFrame.full(pixels);
                AdBoardFrame.Patch difference = previous.get(tile) == pixels ? null
                        : AdBoardFrame.difference(previous.get(tile), pixels);
                if (difference != null) {
                    retain(difference.data());
                }
                reserve(160);
                frameTiles.add(new AdBoardAnimation.Tile(pixels, full, difference));
            }
            frames.add(new AdBoardAnimation.Frame(i, times.get(i), List.copyOf(frameTiles)));
        }
        return new AdBoardAnimation(frames, slides.size() > 1 ? time : 0, bytes);
    }

    private void append(List<List<byte[]>> frames, List<Long> times, byte[] pixels, long time) {
        List<byte[]> previous = frames.isEmpty() ? List.of() : frames.get(frames.size() - 1);
        List<byte[]> tiles = new ArrayList<>();
        for (int tile = 0; tile < width / 128 * (height / 128); tile++) {
            byte[] data = AdBoardFrame.copyTile(pixels, width, tile % columns, tile / columns);
            if (!previous.isEmpty() && Arrays.equals(previous.get(tile), data)) {
                data = previous.get(tile);
            } else {
                ByteBuffer key = ByteBuffer.wrap(data);
                byte[] cached = tilesByPixels.get(key);
                if (cached != null) {
                    data = cached;
                } else {
                    retain(data);
                    reserve(128);
                    tilesByPixels.put(key, data);
                }
            }
            tiles.add(data);
        }
        reserve(128L + tiles.size() * 16L);
        frames.add(tiles);
        times.add(time);
    }

    private void retain(byte[] data) {
        if (retained.put(data, Boolean.TRUE) == null) {
            reserve(data.length + 96L);
        }
    }

    private void reserve(long amount) {
        if (amount > limit - bytes) {
            throw new IllegalArgumentException("Animation exceeds the available adboards.max-cache-mb budget. "
                    + "Reduce board size, slides or max-fps, or increase the cache budget.");
        }
        bytes += amount;
    }

    @SuppressWarnings({"deprecation", "removal"})
    private byte[] loadImage(File file) throws IOException {
        try (var input = ImageIO.createImageInputStream(file)) {
            if (input == null) {
                throw new IOException("Cannot open " + file.getName());
            }
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("Unsupported image: " + file.getName());
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                var param = reader.getDefaultReadParam();
                int sample = Math.max(1, Math.max((reader.getWidth(0) + width - 1) / width,
                        (reader.getHeight(0) + height - 1) / height));
                param.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage source = reader.read(0, param);
                BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = canvas.createGraphics();
                try {
                    double scale = Math.min(width / (double) source.getWidth(), height / (double) source.getHeight());
                    int scaledWidth = Math.max(1, (int) Math.round(source.getWidth() * scale));
                    int scaledHeight = Math.max(1, (int) Math.round(source.getHeight() * scale));
                    graphics.setColor(Color.BLACK);
                    graphics.fillRect(0, 0, width, height);
                    graphics.drawImage(source, (width - scaledWidth) / 2, (height - scaledHeight) / 2,
                            scaledWidth, scaledHeight, null);
                } finally {
                    graphics.dispose();
                }
                return MapPalette.imageToBytes(canvas);
            } finally {
                reader.dispose();
            }
        }
    }
}

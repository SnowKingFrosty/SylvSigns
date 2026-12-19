package com.sylvsigns.adboard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.map.MapPalette;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdBoardAnimationTest {
    @TempDir
    Path imageFolder;

    @Test
    @SuppressWarnings("deprecation")
    void imageDecodeResizeAndPaletteConversionFinishBeforePlayback() throws Exception {
        BufferedImage image = new BufferedImage(512, 256, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, 512, 256);
        graphics.dispose();
        Path file = imageFolder.resolve("slide.png");
        ImageIO.write(image, "png", file.toFile());
        AdBoardAnimation animation = new AdBoardAnimationBuilder(1, 1, 20, 1024 * 1024)
                .build(imageFolder.toFile(), List.of(new AdSlide("slide.png", 5)));
        Files.delete(file);
        byte[] pixels = animation.frameAt(1000).tiles().get(0).pixels();
        assertEquals(MapPalette.matchColor(Color.BLACK), pixels[0]);
        assertEquals(MapPalette.matchColor(Color.RED), pixels[64 * 128 + 64]);
        assertSame(pixels, animation.frameAt(20_000).tiles().get(0).pixels());
    }

    @Test
    void precomputesVerticalFramesAndDeltasIncludingLoopBoundary() {
        byte[] first = solid((byte) 45);
        byte[] second = solid((byte) 76);
        AdBoardAnimation animation = new AdBoardAnimationBuilder(1, 1, 2, 8 * 1024 * 1024)
                .build(List.of(new AdSlide("a", 1), new AdSlide("b", 2)), List.of(first, second));
        assertArrayEquals(first, animation.frameAt(0).tiles().get(0).pixels());
        assertSame(animation.frameAt(0), animation.frameAt(1499));
        byte[] transitioning = animation.frameAt(1500).tiles().get(0).pixels();
        assertEquals(45, transitioning[0]);
        assertEquals(76, transitioning[transitioning.length - 1]);
        assertArrayEquals(second, animation.frameAt(2500).tiles().get(0).pixels());
        assertSame(animation.frameAt(0), animation.frameAt(6000));

        AdBoardAnimation.Frame previous = animation.frameAt(5999);
        for (long time : new long[] {0, 1500, 2000, 2500, 5000, 5500}) {
            AdBoardAnimation.Frame current = animation.frameAt(time);
            assertTrue(animation.follows(previous.index(), current.index()));
            byte[] reconstructed = previous.tiles().get(0).pixels().clone();
            AdBoardFrame.Patch patch = current.tiles().get(0).difference();
            if (patch != null) {
                for (int y = 0; y < patch.height(); y++) {
                    System.arraycopy(patch.data(), y * patch.width(), reconstructed,
                            (patch.y() + y) * 128 + patch.x(), patch.width());
                }
            }
            assertArrayEquals(current.tiles().get(0).pixels(), reconstructed);
            previous = current;
        }
    }

    @Test
    void staticSlideHasOnlyOneReusableFrame() {
        byte[] pixels = solid((byte) 45);
        AdBoardAnimation animation = new AdBoardAnimationBuilder(1, 1, 20, 1024 * 1024)
                .build(List.of(new AdSlide("a", 5)), List.of(pixels));
        assertSame(animation.frameAt(0), animation.frameAt(100_000));
        assertNull(animation.frameAt(0).tiles().get(0).difference());
    }

    @Test
    void unchangedTransitionTilesSharePixelArrays() {
        byte[] pixels = solid((byte) 45);
        AdBoardAnimation animation = new AdBoardAnimationBuilder(1, 1, 20, 1024 * 1024)
                .build(List.of(new AdSlide("a", 1), new AdSlide("b", 1)), List.of(pixels, pixels));
        assertSame(animation.frameAt(0).tiles().get(0).pixels(), animation.frameAt(1500).tiles().get(0).pixels());
        assertNull(animation.frameAt(1500).tiles().get(0).difference());
    }

    @Test
    void repeatedNonConsecutiveTilesAreReusedForSkippedFrameUpdates() {
        AdBoardAnimation animation = new AdBoardAnimationBuilder(1, 1, 2, 8 * 1024 * 1024)
                .build(List.of(new AdSlide("a", 1), new AdSlide("b", 1), new AdSlide("a", 1)),
                        List.of(solid((byte) 45), solid((byte) 76), solid((byte) 45)));
        assertSame(animation.frameAt(0).tiles().get(0).pixels(), animation.frameAt(5000).tiles().get(0).pixels());
    }

    @Test
    void cacheLimitRejectsOversizedAnimations() {
        assertThrows(IllegalArgumentException.class, () -> new AdBoardAnimationBuilder(16, 16, 20, 1024 * 1024));
        AdBoardAnimationBuilder builder = new AdBoardAnimationBuilder(1, 1, 20, 600_000);
        assertThrows(IllegalArgumentException.class, () -> builder.build(
                List.of(new AdSlide("a", 1), new AdSlide("b", 1)), List.of(solid((byte) 45), solid((byte) 76))));
    }

    @Test
    void playbackClockPausesWithoutViewers() {
        AdBoardPlayback playback = new AdBoardPlayback();
        assertEquals(0, playback.advance(1000, true));
        assertEquals(500, playback.advance(1500, true));
        assertEquals(500, playback.advance(2000, false));
        assertEquals(500, playback.advance(9000, false));
        assertEquals(500, playback.advance(10_000, true));
        assertEquals(1000, playback.advance(10_500, true));
    }

    private static byte[] solid(byte color) {
        byte[] pixels = new byte[128 * 128];
        Arrays.fill(pixels, color);
        return pixels;
    }
}

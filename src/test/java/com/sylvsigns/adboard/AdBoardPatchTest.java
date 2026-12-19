package com.sylvsigns.adboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdBoardPatchTest {
    @Test
    void skipsUnchangedTiles() {
        byte[] tile = new byte[128 * 128];
        assertNull(AdBoardFrame.difference(tile, tile.clone()));
    }

    @Test
    void sendsOnlyChangedRectangleAndReconstructsFullTile() {
        byte[] previous = new byte[128 * 128];
        byte[] tile = previous.clone();
        tile[10 * 128 + 20] = 45;
        tile[12 * 128 + 22] = 76;

        AdBoardFrame.Patch patch = AdBoardFrame.difference(previous, tile);
        assertEquals(20, patch.x());
        assertEquals(10, patch.y());
        assertEquals(3, patch.width());
        assertEquals(3, patch.height());
        assertEquals(9, patch.data().length);
        byte[] reconstructed = previous.clone();
        for (int y = 0; y < patch.height(); y++) {
            System.arraycopy(patch.data(), y * patch.width(), reconstructed,
                    (patch.y() + y) * 128 + patch.x(), patch.width());
        }
        assertArrayEquals(tile, reconstructed);
    }

    @Test
    void includesBottomRightPixel() {
        byte[] previous = new byte[128 * 128];
        byte[] tile = previous.clone();
        tile[tile.length - 1] = 45;
        AdBoardFrame.Patch patch = AdBoardFrame.difference(previous, tile);
        assertEquals(127, patch.x());
        assertEquals(127, patch.y());
        assertEquals(1, patch.width());
        assertEquals(1, patch.height());
        assertArrayEquals(new byte[] {45}, patch.data());
    }

    @Test
    void sendsFullTileWithoutPreviousFrame() {
        byte[] tile = new byte[128 * 128];
        AdBoardFrame.Patch patch = AdBoardFrame.difference(null, tile);
        assertEquals(0, patch.x());
        assertEquals(0, patch.y());
        assertEquals(128, patch.width());
        assertEquals(128, patch.height());
        assertArrayEquals(tile, patch.data());
    }
}

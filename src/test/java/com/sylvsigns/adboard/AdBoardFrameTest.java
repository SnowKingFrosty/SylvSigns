package com.sylvsigns.adboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdBoardFrameTest {
    @Test
    void extractsTilesInRowMajorOrder() {
        int size = AdBoardRenderer.TILE;
        int stride = size * 3;
        byte[] frame = new byte[stride * size * 2];
        for (int y = 0; y < size * 2; y++) {
            for (int x = 0; x < stride; x++) {
                frame[y * stride + x] = (byte) ((x / size) + 10 * (y / size) + y);
            }
        }

        for (int tileY = 0; tileY < 2; tileY++) {
            for (int tileX = 0; tileX < 3; tileX++) {
                byte[] tile = AdBoardFrame.copyTile(frame, stride, tileX, tileY);
                assertEquals(size * size, tile.length);
                for (int y = 0; y < size; y++) {
                    byte[] expected = new byte[size];
                    System.arraycopy(frame, (tileY * size + y) * stride + tileX * size, expected, 0, size);
                    byte[] row = new byte[size];
                    System.arraycopy(tile, y * size, row, 0, size);
                    assertArrayEquals(expected, row);
                }
            }
        }
    }
}

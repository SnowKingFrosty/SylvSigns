package com.sylvsigns.adboard;

final class AdBoardFrame {
    private AdBoardFrame() {
    }

    static byte[] copyTile(byte[] frame, int stride, int tileX, int tileY) {
        int size = AdBoardRenderer.TILE;
        byte[] tile = new byte[size * size];
        for (int y = 0; y < size; y++) {
            System.arraycopy(frame, (tileY * size + y) * stride + tileX * size,
                    tile, y * size, size);
        }
        return tile;
    }
}

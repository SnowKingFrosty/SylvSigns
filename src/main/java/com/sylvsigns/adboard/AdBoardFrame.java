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

    record Patch(int x, int y, int width, int height, byte[] data) {
    }

    static Patch full(byte[] tile) {
        return new Patch(0, 0, AdBoardRenderer.TILE, AdBoardRenderer.TILE, tile);
    }

    static Patch difference(byte[] previous, byte[] tile) {
        if (previous == null) {
            return full(tile);
        }
        int size = AdBoardRenderer.TILE;
        int minX = size, minY = size, maxX = -1, maxY = -1;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int index = y * size + x;
                if (previous[index] != tile[index]) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return null;
        }
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        if (width == size && height == size) {
            return full(tile);
        }
        byte[] data = new byte[width * height];
        for (int y = 0; y < height; y++) {
            System.arraycopy(tile, (minY + y) * size + minX, data, y * width, width);
        }
        return new Patch(minX, minY, width, height, data);
    }
}

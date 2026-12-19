package com.sylvsigns.adboard;

import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

/** Draws one 128x128 tile of an ad board from the board's shared frame. */
public class AdTileRenderer extends MapRenderer {
    private final AdBoardRenderer renderer;
    private final int tileX;
    private final int tileY;
    private MapCanvas lastCanvas;
    private byte[] lastTile;

    public AdTileRenderer(AdBoardRenderer renderer, int tileX, int tileY) {
        this.renderer = renderer;
        this.tileX = tileX;
        this.tileY = tileY;
    }

    public AdBoard getBoard() {
        return renderer.getBoard();
    }

    @Override
    public void render(MapView map, MapCanvas canvas, Player player) {
        byte[] tile = renderer.getTile(tileX, tileY);
        if (canvas == lastCanvas && tile == lastTile) {
            return;
        }
        int t = AdBoardRenderer.TILE;
        for (int y = 0; y < t; y++) {
            int base = y * t;
            for (int x = 0; x < t; x++) {
                canvas.setPixel(x, y, tile[base + x]);
            }
        }
        lastCanvas = canvas;
        lastTile = tile;
    }
}

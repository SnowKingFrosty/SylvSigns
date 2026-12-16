package com.sylvsigns.adboard;

import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

/** Draws one 128x128 tile of an ad board. */
public class AdTileRenderer extends MapRenderer {
    private final AdBoardRenderer renderer;
    private final int tileX;
    private final int tileY;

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
        var frame = renderer.getFrame(System.currentTimeMillis());
        int t = AdBoardRenderer.TILE;
        canvas.drawImage(0, 0, frame.getSubimage(tileX * t, tileY * t, t, t));
    }
}

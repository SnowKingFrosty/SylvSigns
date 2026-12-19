package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import org.bukkit.map.MapPalette;

import java.awt.Color;
import java.util.Arrays;

/** Playback only selects immutable, asynchronously prepared frames. */
public class AdBoardRenderer {
    public static final int TILE = 128;
    @SuppressWarnings({"deprecation", "removal"})
    static final byte BLANK = MapPalette.matchColor(Color.BLACK);
    private static final byte[] BLANK_TILE = blankTile();

    private final AdBoard board;
    private AdBoardAnimation animation;
    private AdBoardAnimation.Frame frame;

    public AdBoardRenderer(SylvSigns plugin, AdBoard board) {
        this.board = board;
    }

    public AdBoard getBoard() {
        return board;
    }

    void install(AdBoardAnimation animation) {
        this.animation = animation;
        this.frame = animation.frameAt(0);
    }

    void clear() {
        animation = null;
        frame = null;
    }

    AdBoardAnimation animation() {
        return animation;
    }

    AdBoardAnimation.Frame selectFrame(long elapsedMs) {
        frame = animation.frameAt(elapsedMs);
        return frame;
    }

    byte[] getTile(int x, int y) {
        return frame == null ? BLANK_TILE : frame.tiles().get(y * board.getWidth() + x).pixels();
    }

    private static byte[] blankTile() {
        byte[] pixels = new byte[TILE * TILE];
        Arrays.fill(pixels, BLANK);
        return pixels;
    }
}

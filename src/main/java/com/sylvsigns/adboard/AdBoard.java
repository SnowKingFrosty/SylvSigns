package com.sylvsigns.adboard;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdBoard {
    private final String id;
    private final int width;
    private final int height;
    private boolean glowing;
    private final List<AdSlide> slides = new ArrayList<>();
    // Map ids of the tiles in row-major order (index = y * width + x)
    private final List<Integer> mapIds = new ArrayList<>();
    private final List<UUID> frames = new ArrayList<>();
    private volatile int version = 0;

    public AdBoard(String id, int width, int height) {
        this.id = id;
        this.width = width;
        this.height = height;
    }

    public String getId() {
        return id;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isGlowing() {
        return glowing;
    }

    public void setGlowing(boolean glowing) {
        this.glowing = glowing;
    }

    public List<AdSlide> getSlides() {
        return slides;
    }

    public List<Integer> getMapIds() {
        return mapIds;
    }

    public List<UUID> getFrames() {
        return frames;
    }

    /** Incremented on every content change so renderers can drop cached frames. */
    public int getVersion() {
        return version;
    }

    public void touch() {
        version++;
    }
}

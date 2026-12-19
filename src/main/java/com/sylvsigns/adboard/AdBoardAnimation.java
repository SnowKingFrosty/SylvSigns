package com.sylvsigns.adboard;

import java.util.List;

/** Immutable, fully prepared frames. No pixel processing is needed to select a frame. */
final class AdBoardAnimation {
    record Tile(byte[] pixels, AdBoardFrame.Patch full, AdBoardFrame.Patch difference) {
    }

    record Frame(int index, long startsAtMs, List<Tile> tiles) {
    }

    private final List<Frame> frames;
    private final long durationMs;
    private final long bytes;

    AdBoardAnimation(List<Frame> frames, long durationMs, long bytes) {
        this.frames = List.copyOf(frames);
        this.durationMs = durationMs;
        this.bytes = bytes;
    }

    Frame frameAt(long elapsedMs) {
        long position = durationMs == 0 ? 0 : Math.floorMod(elapsedMs, durationMs);
        int low = 0;
        int high = frames.size() - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (frames.get(mid).startsAtMs() <= position) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return frames.get(low);
    }

    boolean follows(int previous, int current) {
        return previous >= 0 && (previous + 1) % frames.size() == current;
    }

    long bytes() {
        return bytes;
    }
}

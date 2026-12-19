package com.sylvsigns.adboard;

/** Clock advances only while a board has active viewers. */
final class AdBoardPlayback {
    private long elapsedMs;
    private long previousMs;
    private boolean active;

    long advance(long nowMs, boolean hasViewers) {
        if (active && hasViewers) {
            elapsedMs += Math.max(0, nowMs - previousMs);
        }
        previousMs = nowMs;
        active = hasViewers;
        return elapsedMs;
    }
}

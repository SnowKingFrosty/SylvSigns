package com.sylvsigns.adboard;

final class AdBoardTransition {
    private AdBoardTransition() {
    }

    static int offset(double progress, int height) {
        return (int) Math.round(progress * progress * (3 - 2 * progress) * height);
    }

    static void scrollUp(byte[] current, byte[] next, byte[] output, int width, int height, int offset) {
        int remaining = (height - offset) * width;
        System.arraycopy(current, offset * width, output, 0, remaining);
        System.arraycopy(next, 0, output, remaining, offset * width);
    }
}

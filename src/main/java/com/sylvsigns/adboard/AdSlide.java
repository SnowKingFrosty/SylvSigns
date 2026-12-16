package com.sylvsigns.adboard;

public class AdSlide {
    public static final int MIN_SECONDS = 1;
    public static final int MAX_SECONDS = 300;

    private final String file;
    private int seconds;

    public AdSlide(String file, int seconds) {
        this.file = file;
        this.seconds = clamp(seconds);
    }

    public String getFile() {
        return file;
    }

    public int getSeconds() {
        return seconds;
    }

    public void setSeconds(int seconds) {
        this.seconds = clamp(seconds);
    }

    private static int clamp(int s) {
        return Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, s));
    }
}

package com.sylvsigns.signs;

import java.awt.Color;

public enum SignStyle {
    SNR("SNR", new Color(0, 102, 255)),      // Blue background
    METRO("Metro", new Color(0, 0, 0));       // Black background

    private final String styleName;
    private final Color backgroundColor;

    SignStyle(String styleName, Color backgroundColor) {
        this.styleName = styleName;
        this.backgroundColor = backgroundColor;
    }

    public String getStyleName() {
        return styleName;
    }

    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public int getBackgroundColorRGB() {
        return backgroundColor.getRGB();
    }
}

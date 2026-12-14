package com.sylvsigns.wayfinding;

import java.util.UUID;

public class WayfindingElement {
    public enum ElementType {
        ARROW("Arrow", 0),
        LINE_LOGO("Line", 1),
        EXIT("Exit", 2),
        PLATFORM("Platform", 3);

        private final String displayName;
        private final int index;

        ElementType(String displayName, int index) {
            this.displayName = displayName;
            this.index = index;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getIndex() {
            return index;
        }

        public static ElementType fromIndex(int index) {
            for (ElementType type : values()) {
                if (type.index == index) {
                    return type;
                }
            }
            return ARROW;
        }
    }

    public enum ArrowDirection {
        UP("Up", 0, 0, -1),
        UP_RIGHT("Up-Right", 1, 1, -1),
        RIGHT("Right", 2, 1, 0),
        DOWN_RIGHT("Down-Right", 3, 1, 1),
        DOWN("Down", 4, 0, 1),
        DOWN_LEFT("Down-Left", 5, -1, 1),
        LEFT("Left", 6, -1, 0),
        UP_LEFT("Up-Left", 7, -1, -1);

        private final String displayName;
        private final int index;
        private final int dx;
        private final int dy;

        ArrowDirection(String displayName, int index, int dx, int dy) {
            this.displayName = displayName;
            this.index = index;
            this.dx = dx;
            this.dy = dy;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getIndex() {
            return index;
        }

        public int getDx() {
            return dx;
        }

        public int getDy() {
            return dy;
        }

        public static ArrowDirection fromIndex(int index) {
            for (ArrowDirection dir : values()) {
                if (dir.index == index) {
                    return dir;
                }
            }
            return UP;
        }

        public static ArrowDirection fromString(String name) {
            try {
                return ArrowDirection.valueOf(name.toUpperCase().replace("-", "_"));
            } catch (IllegalArgumentException e) {
                return UP;
            }
        }
    }

    private UUID id;
    private ElementType type;
    private int x;
    private int y;
    private int z;
    private double scale;
    private String data;
    private String color;

    public WayfindingElement(ElementType type, int x, int y) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = 0;
        this.scale = 1.0;
        this.data = "";
        this.color = "FFFFFF";
    }

    // Getters and setters
    public UUID getId() {
        return id;
    }

    public ElementType getType() {
        return type;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getZ() {
        return z;
    }

    public void setZ(int z) {
        this.z = z;
    }

    public double getScale() {
        return scale;
    }

    public void setScale(double scale) {
        this.scale = Math.max(0.5, Math.min(2.0, scale));
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    // Utility methods
    public String getDisplayName() {
        switch (type) {
            case ARROW:
                return "Arrow (" + data + ")";
            case LINE_LOGO:
                return "Line: " + data;
            case EXIT:
                return "Exit #" + data;
            case PLATFORM:
                return "Platform: " + getPlatformName();
            default:
                return "Unknown";
        }
    }

    // Platform-specific helper methods
    public String getPlatformName() {
        if (data.isEmpty()) return "";
        int sepIndex = data.indexOf('|');
        return sepIndex >= 0 ? data.substring(0, sepIndex) : data;
    }

    public String getPlatformDestination() {
        if (data.isEmpty()) return "";
        int sepIndex = data.indexOf('|');
        return sepIndex >= 0 ? data.substring(sepIndex + 1) : "";
    }
}

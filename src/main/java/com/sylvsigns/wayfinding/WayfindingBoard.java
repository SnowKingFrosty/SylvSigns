package com.sylvsigns.wayfinding;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class WayfindingBoard {
    private String name;
    private int width;
    private int height;
    private UUID id;
    private List<WayfindingElement> elements;
    private long createdAt;

    public WayfindingBoard(String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.id = UUID.randomUUID();
        this.elements = new ArrayList<>();
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and setters
    public String getName() {
        return name;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public UUID getId() {
        return id;
    }

    public List<WayfindingElement> getElements() {
        return elements;
    }

    public void addElement(WayfindingElement element) {
        elements.add(element);
    }

    public void removeElement(UUID elementId) {
        elements.removeIf(e -> e.getId().equals(elementId));
    }

    public WayfindingElement getElementById(UUID elementId) {
        return elements.stream()
                .filter(e -> e.getId().equals(elementId))
                .findFirst()
                .orElse(null);
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}

package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** Menu-driven map editor for an ad board. Input comes from W/S/A/D, Space and Shift while the map is held. */
public class AdBoardEditorRenderer extends MapRenderer {
    public enum Result { NONE, CLOSE }

    private enum Screen { MAIN, SLIDE, PICK }

    private static final int ROW_H = 11;
    private static final int ROWS = 9;
    private static final int LIST_TOP = 16;

    private final SylvSigns plugin;
    private final AdBoard board;
    private Screen screen = Screen.MAIN;
    private int cursor = 0;
    private int editingSlide = -1;
    private List<String> pickFiles = new ArrayList<>();
    private String status = "";

    public AdBoardEditorRenderer(SylvSigns plugin, AdBoard board) {
        this.plugin = plugin;
        this.board = board;
    }

    public AdBoard getBoard() {
        return board;
    }

    private List<String> rows() {
        if (screen == Screen.SLIDE && editingSlide >= board.getSlides().size()) {
            backToMain();
            status = "Slide was removed";
        }
        List<String> rows = new ArrayList<>();
        switch (screen) {
            case MAIN -> {
                for (int i = 0; i < board.getSlides().size(); i++) {
                    AdSlide s = board.getSlides().get(i);
                    rows.add((i + 1) + ". " + s.getFile() + " (" + s.getSeconds() + "s)");
                }
                rows.add("+ Add image");
                rows.add("Glow: " + (board.isGlowing() ? "ON" : "OFF"));
                rows.add("Close editor");
            }
            case SLIDE -> {
                AdSlide s = board.getSlides().get(editingSlide);
                rows.add("Time +1s (now " + s.getSeconds() + "s)");
                rows.add("Time -1s");
                rows.add("Time +10s");
                rows.add("Time -10s");
                rows.add("Move up");
                rows.add("Move down");
                rows.add("Remove");
                rows.add("Back");
            }
            case PICK -> {
                rows.addAll(pickFiles);
                rows.add("Back");
            }
        }
        return rows;
    }

    public void move(int delta) {
        int size = rows().size();
        cursor = ((cursor + delta) % size + size) % size;
    }

    /** Shift: leave the current sub-screen, or close the editor from the main screen. */
    public Result back() {
        status = "";
        if (screen == Screen.MAIN) {
            return Result.CLOSE;
        }
        backToMain();
        return Result.NONE;
    }

    /** A/D: tweak the highlighted slide's time by one second, or page through the image list. */
    public void adjust(int delta) {
        rows();
        status = "";
        switch (screen) {
            case MAIN -> {
                if (cursor < board.getSlides().size()) {
                    AdSlide s = board.getSlides().get(cursor);
                    s.setSeconds(s.getSeconds() + delta);
                    commit();
                    status = "Slide " + (cursor + 1) + ": " + s.getSeconds() + "s";
                }
            }
            case SLIDE -> {
                AdSlide s = board.getSlides().get(editingSlide);
                s.setSeconds(s.getSeconds() + delta);
                commit();
                status = "Time: " + s.getSeconds() + "s";
            }
            case PICK -> {
                int size = rows().size();
                cursor = Math.max(0, Math.min(size - 1, cursor + delta * ROWS));
            }
        }
    }

    public Result activate() {
        status = "";
        List<String> rows = rows();
        if (cursor >= rows.size()) {
            cursor = 0;
            return Result.NONE;
        }
        switch (screen) {
            case MAIN -> {
                int n = board.getSlides().size();
                if (cursor < n) {
                    editingSlide = cursor;
                    screen = Screen.SLIDE;
                    cursor = 0;
                } else if (cursor == n) {
                    pickFiles = plugin.getAdBoardManager().listAdFiles();
                    screen = Screen.PICK;
                    cursor = 0;
                    if (pickFiles.isEmpty()) {
                        status = "ads folder is empty";
                    }
                } else if (cursor == n + 1) {
                    board.setGlowing(!board.isGlowing());
                    commit();
                    plugin.getAdBoardManager().applyGlow(board);
                } else {
                    return Result.CLOSE;
                }
            }
            case SLIDE -> {
                var slides = board.getSlides();
                AdSlide s = slides.get(editingSlide);
                switch (cursor) {
                    case 0 -> s.setSeconds(s.getSeconds() + 1);
                    case 1 -> s.setSeconds(s.getSeconds() - 1);
                    case 2 -> s.setSeconds(s.getSeconds() + 10);
                    case 3 -> s.setSeconds(s.getSeconds() - 10);
                    case 4 -> {
                        if (editingSlide > 0) {
                            slides.add(editingSlide - 1, slides.remove(editingSlide));
                            editingSlide--;
                        }
                    }
                    case 5 -> {
                        if (editingSlide < slides.size() - 1) {
                            slides.add(editingSlide + 1, slides.remove(editingSlide));
                            editingSlide++;
                        }
                    }
                    case 6 -> {
                        slides.remove(editingSlide);
                        backToMain();
                    }
                    default -> backToMain();
                }
                if (cursor <= 6) {
                    commit();
                }
            }
            case PICK -> {
                if (cursor < pickFiles.size()) {
                    board.getSlides().add(new AdSlide(pickFiles.get(cursor), 5));
                    commit();
                    backToMain();
                    cursor = board.getSlides().size() - 1;
                } else {
                    backToMain();
                }
            }
        }
        return Result.NONE;
    }

    private void backToMain() {
        screen = Screen.MAIN;
        cursor = 0;
        editingSlide = -1;
    }

    private void commit() {
        board.touch();
        plugin.getAdBoardManager().save(board);
    }

    @Override
    public void render(MapView map, MapCanvas canvas, Player player) {
        canvas.drawImage(0, 0, renderImage());
    }

    public BufferedImage renderImage() {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(new Color(30, 30, 40));
        g.fillRect(0, 0, 128, 128);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));

        g.setColor(new Color(0, 100, 200));
        g.fillRect(0, 0, 128, 13);
        g.setColor(Color.WHITE);
        String title = switch (screen) {
            case MAIN -> "AdBoard: " + board.getId();
            case SLIDE -> "Edit slide " + (editingSlide + 1);
            case PICK -> "Pick image (ads/)";
        };
        g.drawString(clip(g, title, 124), 2, 10);

        List<String> rows = rows();
        int start = Math.max(0, Math.min(cursor - ROWS / 2, rows.size() - ROWS));
        for (int i = 0; i < ROWS && start + i < rows.size(); i++) {
            int y = LIST_TOP + i * ROW_H;
            boolean sel = start + i == cursor;
            if (sel) {
                g.setColor(new Color(255, 200, 0));
                g.fillRect(0, y, 128, ROW_H);
            }
            g.setColor(sel ? Color.BLACK : Color.WHITE);
            g.drawString(clip(g, rows.get(start + i), 124), 2, y + 9);
        }

        g.setColor(new Color(150, 150, 150));
        g.drawString(status.isEmpty() ? "W/S: move  Space: select" : status, 2, 119);
        g.drawString(screen == Screen.PICK ? "A/D: page  Shift: back" : "A/D: time  Shift: back", 2, 127);
        g.dispose();
        return img;
    }

    private static String clip(Graphics2D g, String text, int maxWidth) {
        var fm = g.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        while (text.length() > 1 && fm.stringWidth(text + "..") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "..";
    }
}

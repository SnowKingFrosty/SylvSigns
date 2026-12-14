package com.sylvsigns.wayfinding;

import com.sylvsigns.SylvSigns;
import org.bukkit.entity.Player;

import java.io.*;
import java.util.*;

public class WayfindingManager {
    private final SylvSigns plugin;
    private final Map<String, WayfindingBoard> boards;
    private final Map<UUID, Player> editingSessions;
    private final File dataFolder;

    public WayfindingManager(SylvSigns plugin) {
        this.plugin = plugin;
        this.boards = new HashMap<>();
        this.editingSessions = new HashMap<>();
        this.dataFolder = new File(plugin.getDataFolder(), "wayfinding");
        
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        
        loadBoards();
    }

    public WayfindingBoard createBoard(String name, int width, int height) {
        WayfindingBoard board = new WayfindingBoard(name, width, height);
        boards.put(name.toLowerCase(), board);
        saveBoard(board);
        return board;
    }

    public WayfindingBoard getBoard(String name) {
        return boards.get(name.toLowerCase());
    }

    public List<WayfindingBoard> getAllBoards() {
        return new ArrayList<>(boards.values());
    }

    public void deleteBoard(String name) {
        boards.remove(name.toLowerCase());
        File boardFile = new File(dataFolder, name.toLowerCase() + ".dat");
        if (boardFile.exists()) {
            boardFile.delete();
        }
    }

    public void saveBoard(WayfindingBoard board) {
        File boardFile = new File(dataFolder, board.getName().toLowerCase() + ".dat");
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(boardFile))) {
            oos.writeObject(board);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save wayfinding board: " + e.getMessage());
        }
    }

    private void loadBoards() {
        if (!dataFolder.exists()) {
            return;
        }

        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".dat"));
        if (files != null) {
            for (File file : files) {
                try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                    WayfindingBoard board = (WayfindingBoard) ois.readObject();
                    boards.put(board.getName().toLowerCase(), board);
                } catch (IOException | ClassNotFoundException e) {
                    plugin.getLogger().warning("Failed to load wayfinding board: " + e.getMessage());
                }
            }
        }
    }

    public void startEditing(Player player, WayfindingBoard board) {
        editingSessions.put(board.getId(), player);
        player.sendMessage("§aEntering wayfinding editor for '" + board.getName() + "'");
    }

    public void stopEditing(UUID boardId) {
        Player player = editingSessions.remove(boardId);
        if (player != null) {
            player.sendMessage("§eExited wayfinding editor");
        }
    }

    public Player getEditor(UUID boardId) {
        return editingSessions.get(boardId);
    }

    public WayfindingBoard getBoardByPlayer(Player player) {
        for (Map.Entry<UUID, Player> entry : editingSessions.entrySet()) {
            if (entry.getValue().equals(player)) {
                return getBoard(entry.getKey());
            }
        }
        return null;
    }

    private WayfindingBoard getBoard(UUID boardId) {
        return boards.values().stream()
                .filter(b -> b.getId().equals(boardId))
                .findFirst()
                .orElse(null);
    }
}

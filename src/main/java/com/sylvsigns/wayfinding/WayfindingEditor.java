package com.sylvsigns.wayfinding;

import org.bukkit.entity.Player;

public class WayfindingEditor {
    private final WayfindingBoard board;
    private final Player player;
    private final WayfindingMapEditor mapEditor;

    public WayfindingEditor(WayfindingBoard board, Player player, WayfindingMapEditor mapEditor) {
        this.board = board;
        this.player = player;
        this.mapEditor = mapEditor;
    }

    public void showHelp() {
        player.sendMessage("§6=== Wayfinding Editor Help ===");
        player.sendMessage("§eHold an item and:");
        player.sendMessage("§c- Left Click: Select/Move element");
        player.sendMessage("§c- Right Click: Open element menu");
        player.sendMessage("§c- Shift + Left Click: Delete element");
        player.sendMessage("§e");
        player.sendMessage("§eCommands:");
        player.sendMessage("§c- /wayfind add arrow <direction>");
        player.sendMessage("§c- /wayfind add logo <name>");
        player.sendMessage("§c- /wayfind add exit <number> <street>");
        player.sendMessage("§c- /wayfind move <x> <y>");
        player.sendMessage("§c- /wayfind zoom <level>");
        player.sendMessage("§c- /wayfind info");
        player.sendMessage("§c- /wayfind save");
        player.sendMessage("§c- /wayfind exit");
    }

    public void showElementInfo(WayfindingElement element) {
        player.sendMessage("§6=== Element Info ===");
        player.sendMessage("§eType: §a" + element.getType());
        player.sendMessage("§eData: §a" + element.getData());
        player.sendMessage("§ePosition: §a(" + element.getX() + ", " + element.getY() + ")");
        player.sendMessage("§eID: §7" + element.getId());
    }

    public void showBoardInfo() {
        player.sendMessage("§6=== Board Info ===");
        player.sendMessage("§eName: §a" + board.getName());
        player.sendMessage("§eSize: §a" + board.getWidth() + "x" + board.getHeight());
        player.sendMessage("§eElements: §a" + board.getElements().size());
        player.sendMessage("§eZoom: §a" + mapEditor.getZoom() + "x");
    }

    public void showElementList() {
        player.sendMessage("§6=== Elements List ===");
        if (board.getElements().isEmpty()) {
            player.sendMessage("§cNo elements on this board");
            return;
        }

        for (int i = 0; i < board.getElements().size(); i++) {
            WayfindingElement element = board.getElements().get(i);
            String selected = element.equals(mapEditor.getSelectedElement()) ? "§c[●]" : "§7[ ]";
            player.sendMessage(selected + " §e#" + (i + 1) + " " + element.getDisplayName() + " §7at (" + element.getX() + ", " + element.getY() + ")");
        }
    }
}


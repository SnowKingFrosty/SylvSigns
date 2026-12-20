package com.sylvsigns.commands;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.signs.SignStyle;
import com.sylvsigns.signs.StyledSign;
import com.sylvsigns.wayfinding.WayfindingBoard;
import com.sylvsigns.wayfinding.WayfindingEditor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.Material;

public class SylvBoardCommand implements CommandExecutor {

    private final SylvSigns plugin;

    public SylvBoardCommand(SylvSigns plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be executed by a player!");
            return true;
        }

        Player player = (Player) sender;

        // Check if player has permission
        if (!player.hasPermission("sylvsigns.create")) {
            player.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }

        // Check arguments
        if (args.length < 1) {
            sendUsage(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        if (subCommand.equalsIgnoreCase("create")) {
            return handleCreate(player, args);
        } else if (subCommand.equalsIgnoreCase("get")) {
            return handleGet(player, args);
        } else if (subCommand.equalsIgnoreCase("wayfind")) {
            return handleWayfind(player, args);
        } else if (subCommand.equalsIgnoreCase("adboard")) {
            return handleAdBoard(player, args);
        } else if (subCommand.equalsIgnoreCase("cycle")) {
            return handleCycle(player, args);
        } else if (subCommand.equalsIgnoreCase("logo")) {
            return handleLogo(player, args);
        } else if (subCommand.equalsIgnoreCase("arrow")) {
            return handleArrow(player, args);
        } else {
            player.sendMessage("§cUnknown subcommand! Use 'create', 'get', 'wayfind', 'adboard', 'cycle', 'logo', or 'arrow'.");
            return true;
        }
    }

    private void sendUsage(Player player) {
        player.sendMessage("§c=== SylvBoard Commands ===");
        player.sendMessage("§e/sylvboard create <name> <text> <snr|metro>");
        player.sendMessage("§e/sylvboard get <name>");
        player.sendMessage("§e/sylvboard wayfind create <name> <width> <height>");
        player.sendMessage("§e/sylvboard wayfind select <name>");
        player.sendMessage("§e/sylvboard wayfind list");
        player.sendMessage("§e/sylvboard adboard create <id> <width> <height>");
        player.sendMessage("§e/sylvboard adboard editor [id]");
        player.sendMessage("§e/sylvboard adboard get <id>");
        player.sendMessage("§e/sylvboard adboard list");
    }

    private boolean handleCreate(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage("§cUsage: /sylvboard create <name> <text> <snr|metro>");
            return true;
        }

        String signName = args[1];
        StringBuilder textBuilder = new StringBuilder();
        
        // Find the last argument (style)
        String styleArg = args[args.length - 1].toLowerCase();
        
        // Build the text from arguments 2 to second-to-last
        for (int i = 2; i < args.length - 1; i++) {
            textBuilder.append(args[i]);
            if (i < args.length - 2) {
                textBuilder.append(" ");
            }
        }
        
        String text = textBuilder.toString();
        SignStyle style;

        if (styleArg.equalsIgnoreCase("snr")) {
            style = SignStyle.SNR;
        } else if (styleArg.equalsIgnoreCase("metro")) {
            style = SignStyle.METRO;
        } else {
            player.sendMessage("§cInvalid style! Use 'snr' or 'metro'.");
            return true;
        }

        try {
            StyledSign styledSign = new StyledSign(signName, text, style, plugin);
            giveItem(player, styledSign.create(player));
            player.sendMessage("§a✓ Sign '" + signName + "' created successfully!");
            player.sendMessage("§eRight-click the leftmost block face to place all three station sign maps.");
        } catch (Exception e) {
            player.sendMessage("§c✗ Error creating sign: " + e.getMessage());
            plugin.getLogger().severe("Error creating sign: " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    private boolean handleGet(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sylvboard get <name>");
            return true;
        }

        String mapName = args[1];
        try {
            ItemStack placement = plugin.getStationSignManager().getPlacementItem(mapName);
            if (placement == null) {
                player.sendMessage("§cStation sign '" + mapName + "' not found!");
                return true;
            }

            giveItem(player, placement);
            player.sendMessage("§a✓ You received map '" + mapName + "'!");
            player.sendMessage("§eRight-click the leftmost block face to place all three station sign maps.");
        } catch (Exception e) {
            player.sendMessage("§c✗ Error getting map: " + e.getMessage());
            plugin.getLogger().severe("Error getting map: " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    private boolean handleAdBoard(Player player, String[] args) {
        String usage = "§cUsage: /sylvboard adboard <create|editor|get|list>";
        if (args.length < 2) {
            player.sendMessage(usage);
            return true;
        }
        var manager = plugin.getAdBoardManager();
        switch (args[1].toLowerCase()) {
            case "create" -> {
                if (args.length < 5) {
                    player.sendMessage("§cUsage: /sylvboard adboard create <id> <width> <height>");
                    return true;
                }
                String id = args[2];
                if (!com.sylvsigns.adboard.AdBoardManager.isValidId(id)) {
                    player.sendMessage("§cId may only contain letters, numbers, '_' and '-' (max 32).");
                    return true;
                }
                if (manager.getBoard(id) != null) {
                    player.sendMessage("§cAd board '" + id + "' already exists!");
                    return true;
                }
                int width, height;
                try {
                    width = Integer.parseInt(args[3]);
                    height = Integer.parseInt(args[4]);
                } catch (NumberFormatException e) {
                    player.sendMessage("§cWidth and height must be numbers!");
                    return true;
                }
                int max = com.sylvsigns.adboard.AdBoardManager.MAX_DIMENSION;
                if (width < 1 || height < 1 || width > max || height > max) {
                    player.sendMessage("§cWidth and height must be between 1 and " + max + " blocks!");
                    return true;
                }
                int maxTiles;
                try {
                    maxTiles = manager.getMaxTiles();
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().severe("Invalid ad board configuration: " + e.getMessage());
                    player.sendMessage("§cInvalid ad board configuration: " + e.getMessage());
                    return true;
                }
                if (width * height > maxTiles) {
                    player.sendMessage("§cAd boards are limited to " + maxTiles + " maps in total.");
                    return true;
                }
                var board = manager.createBoard(id, width, height);
                giveItem(player, manager.createPlacementItem(board));
                player.sendMessage("§a✓ Ad board '" + id + "' created (" + width + "x" + height + ")!");
                player.sendMessage("§eRight-click the bottom-left block to place the entire board in invisible item frames.");
                player.sendMessage("§eThe board starts blank. Add images to the plugin's 'ads' folder, then use /sylvboard adboard editor "
                        + id + " to edit it.");
            }
            case "editor" -> {
                com.sylvsigns.adboard.AdBoard board;
                if (args.length >= 3) {
                    board = manager.getBoard(args[2]);
                } else if (manager.getAllBoards().size() == 1) {
                    board = manager.getAllBoards().iterator().next();
                } else {
                    player.sendMessage("§cUsage: /sylvboard adboard editor <id>");
                    return true;
                }
                if (board == null) {
                    player.sendMessage("§cAd board not found!");
                    return true;
                }
                if (!plugin.getServer().getPluginManager().isPluginEnabled("BKCommonLib")) {
                    player.sendMessage("§cThe ad board editor requires BKCommonLib. Install and enable it first.");
                    return true;
                }
                giveItem(player, manager.createEditorItem(board));
                player.sendMessage("§aEditor map given. Hold it to navigate with your movement keys.");
                player.sendMessage(com.sylvsigns.listeners.AdBoardListener.EDITOR_HINT);
            }
            case "get" -> {
                if (args.length < 3 || manager.getBoard(args[2]) == null) {
                    player.sendMessage("§cUsage: /sylvboard adboard get <id> (board must exist)");
                    return true;
                }
                giveItem(player, manager.createPlacementItem(manager.getBoard(args[2])));
                player.sendMessage("§a✓ Received the placement map for '" + args[2] + "'.");
            }
            case "list" -> {
                if (manager.getAllBoards().isEmpty()) {
                    player.sendMessage("§cNo ad boards found!");
                    return true;
                }
                player.sendMessage("§a=== Ad Boards ===");
                for (var b : manager.getAllBoards()) {
                    player.sendMessage("§e" + b.getId() + " §7(" + b.getWidth() + "x" + b.getHeight() + ") §8- "
                            + b.getSlides().size() + " slides, glow " + (b.isGlowing() ? "on" : "off"));
                }
            }
            default -> player.sendMessage(usage);
        }
        return true;
    }

    private void giveItem(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
    }

    private boolean handleWayfind(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sylvboard wayfind <create|select|list>");
            return true;
        }

        String wayfindCommand = args[1].toLowerCase();

        if (wayfindCommand.equalsIgnoreCase("create")) {
            return handleWayfindCreate(player, args);
        } else if (wayfindCommand.equalsIgnoreCase("select")) {
            return handleWayfindSelect(player, args);
        } else if (wayfindCommand.equalsIgnoreCase("list")) {
            return handleWayfindList(player);
        } else {
            player.sendMessage("§cUnknown wayfind command! Use 'create', 'select', or 'list'.");
            return true;
        }
    }

    private boolean handleWayfindCreate(Player player, String[] args) {
        if (args.length < 5) {
            player.sendMessage("§cUsage: /sylvboard wayfind create <name> <width> <height>");
            return true;
        }

        String name = args[2];
        int width, height;

        try {
            width = Integer.parseInt(args[3]);
            height = Integer.parseInt(args[4]);

            if (width < 1 || height < 1 || width > 500 || height > 500) {
                player.sendMessage("§cWidth and height must be between 1 and 500 blocks!");
                return true;
            }
        } catch (NumberFormatException e) {
            player.sendMessage("§cWidth and height must be numbers!");
            return true;
        }

        try {
            WayfindingBoard board = plugin.getWayfindingManager().createBoard(name, width, height);
            MapView mapView = createWayfindingMapView(board);
            giveMapToPlayer(player, mapView, "Wayfinding: " + name);
            player.sendMessage("§a✓ Wayfinding board '" + name + "' created!");
            player.sendMessage("§eRight-click a block to place the map!");
        } catch (Exception e) {
            player.sendMessage("§c✗ Error creating wayfinding board: " + e.getMessage());
            plugin.getLogger().severe("Error creating wayfinding board: " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    private boolean handleWayfindSelect(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage("§cUsage: /sylvboard wayfind select <name>");
            return true;
        }

        String name = args[2];
        WayfindingBoard board = plugin.getWayfindingManager().getBoard(name);

        if (board == null) {
            player.sendMessage("§cWayfinding board '" + name + "' not found!");
            return true;
        }

        try {
            // Create map editor renderer
            com.sylvsigns.wayfinding.WayfindingMapEditor mapEditor = new com.sylvsigns.wayfinding.WayfindingMapEditor(board, plugin);
            MapView mapView = org.bukkit.Bukkit.createMap(org.bukkit.Bukkit.getWorlds().get(0));
            mapView.getRenderers().clear();
            mapView.addRenderer(mapEditor);

            // Give the editor map to the player
            giveMapToPlayer(player, mapView, "Editor: " + name);

            // Start editing session
            ((com.sylvsigns.listeners.WayfindingMapEditorListener) plugin.getEditorListener()).startEditing(player, board, mapEditor, mapView);
        } catch (Exception e) {
            player.sendMessage("§c✗ Error opening editor: " + e.getMessage());
            plugin.getLogger().severe("Error opening editor: " + e.getMessage());
            e.printStackTrace();
        }

        return true;
    }

    private boolean handleWayfindList(Player player) {
        try {
            var boards = plugin.getWayfindingManager().getAllBoards();
            if (boards.isEmpty()) {
                player.sendMessage("§cNo wayfinding boards found!");
                return true;
            }

            player.sendMessage("§a=== Wayfinding Boards ===");
            for (WayfindingBoard board : boards) {
                player.sendMessage("§e" + board.getName() + " §7(" + board.getWidth() + "x" + board.getHeight() + ") §8- " + board.getElements().size() + " elements");
            }
        } catch (Exception e) {
            player.sendMessage("§c✗ Error listing boards: " + e.getMessage());
        }

        return true;
    }

    private MapView createWayfindingMapView(WayfindingBoard board) {
        MapView mapView = org.bukkit.Bukkit.createMap(org.bukkit.Bukkit.getWorlds().get(0));
        mapView.getRenderers().clear();
        mapView.addRenderer(new com.sylvsigns.wayfinding.WayfindingMapEditor(board, plugin));
        return mapView;
    }

    private void giveMapToPlayer(Player player, MapView mapView, String mapName) {
        ItemStack mapItem = new ItemStack(Material.FILLED_MAP);
        MapMeta mapMeta = (MapMeta) mapItem.getItemMeta();
        
        if (mapMeta != null) {
            mapMeta.setMapView(mapView);
            mapMeta.setDisplayName("§b" + mapName);
            mapItem.setItemMeta(mapMeta);
        }
        
        // Add to player's inventory or drop if full
        if (player.getInventory().firstEmpty() != -1) {
            player.getInventory().addItem(mapItem);
        } else {
            player.getWorld().dropItem(player.getLocation(), mapItem);
        }
    }

    private boolean handleCycle(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sylvboard cycle <next|prev>");
            return true;
        }
        
        String direction = args[1].toLowerCase();
        if ("next".equalsIgnoreCase(direction) || "prev".equalsIgnoreCase(direction)) {
            plugin.getEditorListener().cycleType(player, direction);
            return true;
        }
        
        player.sendMessage("§cUsage: /sylvboard cycle <next|prev>");
        return true;
    }

    private boolean handleLogo(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sylvboard logo <next|prev|confirm>");
            return true;
        }
        
        String direction = args[1].toLowerCase();
        if ("next".equalsIgnoreCase(direction) || "prev".equalsIgnoreCase(direction)) {
            plugin.getEditorListener().cycleLogo(player, direction);
            return true;
        } else if ("confirm".equalsIgnoreCase(direction)) {
            plugin.getEditorListener().confirmLogo(player);
            return true;
        }
        
        player.sendMessage("§cUsage: /sylvboard logo <next|prev|confirm>");
        return true;
    }

    private boolean handleArrow(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /sylvboard arrow <next|prev|confirm>");
            return true;
        }
        
        String direction = args[1].toLowerCase();
        if ("next".equalsIgnoreCase(direction) || "prev".equalsIgnoreCase(direction)) {
            plugin.getEditorListener().cycleArrowDirection(player, direction);
            return true;
        } else if ("confirm".equalsIgnoreCase(direction)) {
            plugin.getEditorListener().confirmArrowDirection(player);
            return true;
        }
        
        player.sendMessage("§cUsage: /sylvboard arrow <next|prev|confirm>");
        return true;
    }
}

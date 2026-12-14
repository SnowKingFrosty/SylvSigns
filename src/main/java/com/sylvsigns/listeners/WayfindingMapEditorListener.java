package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.wayfinding.WayfindingBoard;
import com.sylvsigns.wayfinding.WayfindingElement;
import com.sylvsigns.wayfinding.WayfindingEditor;
import com.sylvsigns.wayfinding.WayfindingMapEditor;
import org.bukkit.Bukkit;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WayfindingMapEditorListener implements Listener {
    private final SylvSigns plugin;
    private final Map<UUID, EditingSession> editingSessions;
    private final Map<UUID, String> anvilInputType = new HashMap<>(); // Track what anvil input is for

    private static class EditingSession {
        WayfindingBoard board;
        WayfindingMapEditor mapEditor;
        MapView mapView;
        String pendingInput;
        int pendingX = -1;
        int pendingY = -1;
        int pendingZ = -1;
        double pendingScale = 1.0;
        boolean selectingPlacementLocation = false;
        
        // WASD control state
        int controlMode = 0; // 0=none, 1=position_x, 2=position_y, 3=depth, 4=scale

        EditingSession(WayfindingBoard board, WayfindingMapEditor mapEditor, MapView mapView) {
            this.board = board;
            this.mapEditor = mapEditor;
            this.mapView = mapView;
        }
    }

    public WayfindingMapEditorListener(SylvSigns plugin) {
        this.plugin = plugin;
        this.editingSessions = new HashMap<>();
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        EditingSession session = editingSessions.get(player.getUniqueId());

        if (session == null || !(event.getRightClicked() instanceof ItemFrame)) {
            return;
        }

        ItemFrame frame = (ItemFrame) event.getRightClicked();
        ItemStack item = frame.getItem();

        if (item == null || item.getType() != Material.FILLED_MAP) {
            return;
        }

        MapMeta meta = (MapMeta) item.getItemMeta();
        if (meta == null || !meta.hasMapView() || !meta.getMapView().equals(session.mapView)) {
            return;
        }

        event.setCancelled(true);

        if (event.getPlayer().isSneaking()) {
            // Shift + right click to get more info
            WayfindingEditor editor = new WayfindingEditor(session.board, player, session.mapEditor);
            editor.showBoardInfo();
        } else {
            // Regular right click to show help
            WayfindingEditor editor = new WayfindingEditor(session.board, player, session.mapEditor);
            editor.showHelp();
        }
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        EditingSession session = editingSessions.get(player.getUniqueId());

        if (session == null) {
            return;
        }

        String input = event.getMessage().trim();
        String inputUpper = input.toUpperCase();

        // WASD control mode for property editing
        if (session.mapEditor.isEditingProperty()) {
            event.setCancelled(true);
            WayfindingElement elem = session.mapEditor.getSelectedElement();
            
            if (inputUpper.equals("W")) {
                // Adjust property up
                if (session.controlMode == 1) {
                    session.mapEditor.adjustPositionX(0.01);
                    player.sendMessage("§eX: " + String.format("%.2f", session.mapEditor.getSelectedElement().getX() / 100.0));
                } else if (session.controlMode == 2) {
                    session.mapEditor.adjustPositionY(-0.01);
                    player.sendMessage("§eY: " + String.format("%.2f", session.mapEditor.getSelectedElement().getY() / 100.0));
                } else if (session.controlMode == 3) {
                    session.mapEditor.adjustDepth(1);
                    player.sendMessage("§eZ: " + session.mapEditor.getSelectedElement().getZ());
                } else if (session.controlMode == 4) {
                    session.mapEditor.adjustScale(0.01);
                    player.sendMessage("§eScale: " + String.format("%.2f", session.mapEditor.getSelectedElement().getScale()));
                }
            } else if (inputUpper.equals("S")) {
                // Adjust property down
                if (session.controlMode == 1) {
                    session.mapEditor.adjustPositionX(-0.01);
                    player.sendMessage("§eX: " + String.format("%.2f", session.mapEditor.getSelectedElement().getX() / 100.0));
                } else if (session.controlMode == 2) {
                    session.mapEditor.adjustPositionY(0.01);
                    player.sendMessage("§eY: " + String.format("%.2f", session.mapEditor.getSelectedElement().getY() / 100.0));
                } else if (session.controlMode == 3) {
                    session.mapEditor.adjustDepth(-1);
                    player.sendMessage("§eZ: " + session.mapEditor.getSelectedElement().getZ());
                } else if (session.controlMode == 4) {
                    session.mapEditor.adjustScale(-0.01);
                    player.sendMessage("§eScale: " + String.format("%.2f", session.mapEditor.getSelectedElement().getScale()));
                }
            } else if (inputUpper.equals("D")) {
                // Move to next property
                session.controlMode++;
                if (session.controlMode > 4) session.controlMode = 1;
                String[] modeNames = {"", "Position X", "Position Y", "Depth", "Scale"};
                player.sendMessage("§eNow editing: " + modeNames[session.controlMode]);
            } else if (inputUpper.equals("A")) {
                // Move to previous property
                session.controlMode--;
                if (session.controlMode < 1) session.controlMode = 4;
                String[] modeNames = {"", "Position X", "Position Y", "Depth", "Scale"};
                player.sendMessage("§eNow editing: " + modeNames[session.controlMode]);
            } else if (inputUpper.equals("SPACE")) {
                // Confirm edit
                session.mapEditor.confirmPropertyEdit();
                session.controlMode = 0;
                player.sendMessage("§aProperty edit confirmed!");
            } else if (inputUpper.equals("SHIFT")) {
                // Cancel edit
                session.mapEditor.confirmPropertyEdit();
                session.controlMode = 0;
                player.sendMessage("§cEdit cancelled");
            }
            return;
        }

        // Type selector mode (when adding new element)
        if (session.mapEditor.isAddItemMenuOpen()) {
            event.setCancelled(true);
            
            if (inputUpper.equals("W")) {
                session.mapEditor.previousType();
                player.sendMessage("§eType: " + session.mapEditor.getSelectedType().getDisplayName());
            } else if (inputUpper.equals("S")) {
                session.mapEditor.nextType();
                player.sendMessage("§eType: " + session.mapEditor.getSelectedType().getDisplayName());
            } else if (inputUpper.equals("SPACE")) {
                // Confirm type and proceed to attribute menu
                confirmElementType(player);
            } else if (inputUpper.equals("SHIFT")) {
                session.mapEditor.toggleAddItemMenu();
                player.sendMessage("§cAdd item menu closed");
            }
            return;
        }

        if (session.pendingInput == null) {
            return;
        }

        event.setCancelled(true);

        // SHIFT to exit any pending input menu
        if (inputUpper.equals("SHIFT")) {
            session.pendingInput = null;
            player.closeInventory();
            player.sendMessage("§cExited input menu");
            return;
        }

        switch (session.pendingInput) {
            case "ARROW_DIRECTION":
                if (inputUpper.equals("UP") || inputUpper.equals("DOWN") || inputUpper.equals("LEFT") || inputUpper.equals("RIGHT")) {
                    WayfindingElement arrow = new WayfindingElement(WayfindingElement.ElementType.ARROW, 50, 50);
                    arrow.setData(inputUpper);
                    session.board.addElement(arrow);
                    plugin.getWayfindingManager().saveBoard(session.board);
                    player.sendMessage("§aArrow added facing " + inputUpper);
                    session.pendingInput = null;
                    session.mapEditor.invalidateCache();
                } else {
                    player.sendMessage("§cInvalid direction! Use: UP, DOWN, LEFT, RIGHT");
                }
                break;

            case "LOGO_NAME":
                WayfindingElement logo = new WayfindingElement(WayfindingElement.ElementType.LINE_LOGO, 50, 50);
                logo.setData(input);
                session.board.addElement(logo);
                plugin.getWayfindingManager().saveBoard(session.board);
                player.sendMessage("§aLine logo '" + input + "' added");
                session.pendingInput = null;
                session.mapEditor.invalidateCache();
                break;

            case "EXIT_NUMBER":
                // Now handled by anvil GUI - this is a fallback
                try {
                    int exitNum = Integer.parseInt(input);
                    session.pendingInput = "EXIT_STREET";
                    player.sendMessage("§eEnter the street name:");
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                }
                break;

            case "EXIT_STREET":
                // Extract the exit number from the previous input
                WayfindingElement exit = new WayfindingElement(WayfindingElement.ElementType.EXIT, 50, 50);
                exit.setData(input);
                session.board.addElement(exit);
                plugin.getWayfindingManager().saveBoard(session.board);
                player.sendMessage("§aExit added: " + input);
                session.pendingInput = null;
                session.mapEditor.invalidateCache();
                break;

            case "PLATFORM_NAME":
                // Now handled by anvil GUI - this is a fallback
                WayfindingElement platform = new WayfindingElement(WayfindingElement.ElementType.PLATFORM, 50, 50);
                platform.setData(input);
                session.board.addElement(platform);
                plugin.getWayfindingManager().saveBoard(session.board);
                player.sendMessage("§aPlatform '" + input + "' added");
                session.pendingInput = null;
                session.mapEditor.invalidateCache();
                break;

            case "ELEMENT_X":
                try {
                    session.pendingX = Integer.parseInt(input);
                    if (session.mapEditor.getSelectedElement() != null) {
                        session.pendingInput = "ELEMENT_Y";
                        player.sendMessage("§eEnter Y coordinate:");
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                    session.pendingInput = null;
                }
                break;

            case "ELEMENT_Y":
                try {
                    session.pendingY = Integer.parseInt(input);
                    WayfindingElement selected = session.mapEditor.getSelectedElement();
                    if (selected != null) {
                        session.pendingInput = "ELEMENT_Z";
                        player.sendMessage("§eEnter Z coordinate (depth):");
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                    session.pendingInput = null;
                }
                break;

            case "ELEMENT_Z":
                try {
                    session.pendingZ = Integer.parseInt(input);
                    WayfindingElement selected = session.mapEditor.getSelectedElement();
                    if (selected != null) {
                        session.pendingInput = "ELEMENT_SCALE";
                        player.sendMessage("§eEnter scale (0.5-2.0):");
                    }
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                    session.pendingInput = null;
                }
                break;

            case "ELEMENT_SCALE":
                try {
                    double scale = Double.parseDouble(input);
                    if (scale < 0.5 || scale > 2.0) {
                        player.sendMessage("§cScale must be between 0.5 and 2.0!");
                        break;
                    }
                    WayfindingElement selected = session.mapEditor.getSelectedElement();
                    if (selected != null) {
                        selected.setX(session.pendingX);
                        selected.setY(session.pendingY);
                        selected.setZ(session.pendingZ);
                        selected.setScale(scale);
                        plugin.getWayfindingManager().saveBoard(session.board);
                        player.sendMessage("§aElement updated: (" + session.pendingX + ", " + session.pendingY + ", Z=" + session.pendingZ + ", Scale=" + scale + ")");
                        session.mapEditor.invalidateCache();
                    }
                    session.pendingInput = null;
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                    session.pendingInput = null;
                }
                break;

            case "ZOOM":
                try {
                    int zoom = Integer.parseInt(input);
                    session.mapEditor.setZoom(zoom);
                    player.sendMessage("§aZoom set to " + zoom + "x");
                    session.pendingInput = null;
                    session.mapEditor.invalidateCache();
                } catch (NumberFormatException e) {
                    player.sendMessage("§cThat's not a valid number!");
                    session.pendingInput = null;
                }
                break;
        }
    }

    public void startEditing(Player player, WayfindingBoard board, WayfindingMapEditor mapEditor, MapView mapView) {
        editingSessions.put(player.getUniqueId(), new EditingSession(board, mapEditor, mapView));
        
        WayfindingEditor editor = new WayfindingEditor(board, player, mapEditor);
        player.sendMessage("§a✓ Entered wayfinding editor for '" + board.getName() + "'");
        player.sendMessage("§eHold the map and right-click it for help!");
        editor.showHelp();
    }

    public void stopEditing(Player player) {
        EditingSession session = editingSessions.remove(player.getUniqueId());
        if (session != null) {
            player.sendMessage("§eExited wayfinding editor");
        }
    }

    public EditingSession getSession(Player player) {
        return editingSessions.get(player.getUniqueId());
    }

    public void requestArrowDirection(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.pendingInput = "ARROW_DIRECTION";
            player.sendMessage("§eEnter arrow direction (UP, DOWN, LEFT, RIGHT):");
        }
    }

    public void requestLogoName(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.pendingInput = "LOGO_NAME";
            player.sendMessage("§eEnter line logo name:");
        }
    }

    public void requestExitNumber(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            openAnvilGUI(player, "Exit #", "EXIT_NUMBER");
        }
    }

    public void requestElementPosition(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.pendingInput = "ELEMENT_X";
            player.sendMessage("§eEnter X coordinate:");
        }
    }

    public void requestZoom(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.pendingInput = "ZOOM";
            player.sendMessage("§eEnter zoom level (1-4):");
        }
    }

    public void requestPlatformName(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            openAnvilGUI(player, "Platform Name", "PLATFORM_NAME");
        }
    }

    private void openAnvilGUI(Player player, String itemName, String inputType) {
        anvilInputType.put(player.getUniqueId(), inputType);
        
        // Create an anvil GUI
        Inventory anvilInventory = Bukkit.createInventory(null, 9, "§e" + itemName);
        
        // Create the input item
        ItemStack inputItem = new ItemStack(Material.PAPER);
        ItemMeta meta = inputItem.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(itemName);
            inputItem.setItemMeta(meta);
        }
        
        anvilInventory.setItem(0, inputItem);
        player.openInventory(anvilInventory);
        player.sendMessage("§eEdit the item name and press SHIFT to cancel.");
    }

    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        UUID playerId = player.getUniqueId();
        
        if (!anvilInputType.containsKey(playerId)) {
            return;
        }
        
        String inputType = anvilInputType.remove(playerId);
        EditingSession session = getSession(player);
        
        if (session == null) {
            return;
        }
        
        // Get the renamed item from the inventory
        Inventory inv = event.getInventory();
        ItemStack item = inv.getItem(0);
        
        if (item != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            String input = item.getItemMeta().getDisplayName();
            
            switch (inputType) {
                case "EXIT_NUMBER":
                    try {
                        int exitNum = Integer.parseInt(input);
                        anvilInputType.put(playerId, "EXIT_STREET");
                        player.sendMessage("§eEnter the street name:");
                        // Open another anvil for street name
                        Inventory anvilInventory = Bukkit.createInventory(null, 9, "§eStreet Name");
                        ItemStack streetItem = new ItemStack(Material.PAPER);
                        ItemMeta streetMeta = streetItem.getItemMeta();
                        if (streetMeta != null) {
                            streetMeta.setDisplayName("Street Name");
                            streetItem.setItemMeta(streetMeta);
                        }
                        anvilInventory.setItem(0, streetItem);
                        
                        // Store the exit number for use later
                        session.pendingInput = "EXIT_STREET_" + exitNum;
                        player.openInventory(anvilInventory);
                    } catch (NumberFormatException e) {
                        player.sendMessage("§cThat's not a valid number! Try again.");
                        openAnvilGUI(player, "Exit #", "EXIT_NUMBER");
                    }
                    break;
                    
                case "EXIT_STREET":
                    // Extract the exit number from pending input
                    if (session.pendingInput != null && session.pendingInput.startsWith("EXIT_STREET_")) {
                        String exitNumStr = session.pendingInput.substring("EXIT_STREET_".length());
                        WayfindingElement exit = new WayfindingElement(WayfindingElement.ElementType.EXIT, 50, 50);
                        exit.setData(exitNumStr + " - " + input);
                        session.board.addElement(exit);
                        plugin.getWayfindingManager().saveBoard(session.board);
                        player.sendMessage("§aExit added: " + exitNumStr + " - " + input);
                        session.pendingInput = null;
                        session.mapEditor.invalidateCache();
                    }
                    break;
                    
                case "PLATFORM_NAME":
                    // Store platform name and ask for destination
                    anvilInputType.put(playerId, "PLATFORM_DESTINATION");
                    player.sendMessage("§eEnter destination (or leave empty to skip):");
                    
                    // Open another anvil for destination
                    Inventory anvilInventory = Bukkit.createInventory(null, 9, "§eDestination");
                    ItemStack destItem = new ItemStack(Material.PAPER);
                    ItemMeta destMeta = destItem.getItemMeta();
                    if (destMeta != null) {
                        destMeta.setDisplayName("Destination");
                        destItem.setItemMeta(destMeta);
                    }
                    anvilInventory.setItem(0, destItem);
                    
                    // Store the platform name for use later
                    session.pendingInput = "PLATFORM_DEST_" + input;
                    player.openInventory(anvilInventory);
                    break;
                    
                case "PLATFORM_DESTINATION":
                    // Extract the platform name from pending input
                    if (session.pendingInput != null && session.pendingInput.startsWith("PLATFORM_DEST_")) {
                        String platformName = session.pendingInput.substring("PLATFORM_DEST_".length());
                        WayfindingElement platform = new WayfindingElement(WayfindingElement.ElementType.PLATFORM, 50, 50);
                        
                        // Combine platform name and destination with separator (empty string if no destination)
                        String platformData = input.isEmpty() ? platformName : platformName + "|" + input;
                        platform.setData(platformData);
                        
                        session.board.addElement(platform);
                        plugin.getWayfindingManager().saveBoard(session.board);
                        
                        String message = input.isEmpty() ? 
                            "§aPlatform '" + platformName + "' added" :
                            "§aPlatform '" + platformName + "' → '" + input + "' added";
                        player.sendMessage(message);
                        
                        session.pendingInput = null;
                        session.mapEditor.invalidateCache();
                    }
                    break;
            }
        }
    }

    public void toggleAddItemMenu(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.mapEditor.toggleAddItemMenu();
            if (session.mapEditor.isAddItemMenuOpen()) {
                player.sendMessage("§eAdd Item menu opened. Use /sylvboard cycle next/prev to change type.");
            }
        }
    }

    public void cycleType(Player player, String direction) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isAddItemMenuOpen()) {
            if ("next".equalsIgnoreCase(direction)) {
                session.mapEditor.nextType();
                player.sendMessage("§eSelected type: " + session.mapEditor.getSelectedType().getDisplayName());
            } else if ("prev".equalsIgnoreCase(direction)) {
                session.mapEditor.previousType();
                player.sendMessage("§eSelected type: " + session.mapEditor.getSelectedType().getDisplayName());
            }
        } else {
            player.sendMessage("§cOpen the Add Item menu first!");
        }
    }

    public void confirmAddItem(Player player) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isAddItemMenuOpen()) {
            WayfindingElement.ElementType selectedType = session.mapEditor.getSelectedType();
            session.mapEditor.toggleAddItemMenu();

            switch (selectedType) {
                case ARROW:
                    requestArrowDirection(player);
                    break;
                case LINE_LOGO:
                    openLogoSelector(player);
                    break;
                case EXIT:
                    requestExitNumber(player);
                    break;
                case PLATFORM:
                    requestPlatformName(player);
                    break;
            }
        }
    }

    public void confirmElementType(Player player) {
        confirmAddItem(player);
    }

    public void openLogoSelector(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.mapEditor.openLogoSelector();
            player.sendMessage("§eLogged selector opened. Use /sylvboard logo next/prev to browse, /sylvboard logo confirm to select.");
        }
    }

    public void cycleLogo(Player player, String direction) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isLogoSelectorOpen()) {
            if ("next".equalsIgnoreCase(direction)) {
                session.mapEditor.nextLogo();
                player.sendMessage("§eSelected logo: " + session.mapEditor.getSelectedLogo());
            } else if ("prev".equalsIgnoreCase(direction)) {
                session.mapEditor.previousLogo();
                player.sendMessage("§eSelected logo: " + session.mapEditor.getSelectedLogo());
            }
        }
    }

    public void confirmLogo(Player player) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isLogoSelectorOpen()) {
            String selectedLogo = session.mapEditor.getSelectedLogo();
            session.mapEditor.closeLogoSelector();

            WayfindingElement logo = new WayfindingElement(WayfindingElement.ElementType.LINE_LOGO, 50, 50);
            logo.setData(selectedLogo);
            session.board.addElement(logo);
            plugin.getWayfindingManager().saveBoard(session.board);
            player.sendMessage("§aLine logo '" + selectedLogo + "' added");
            session.mapEditor.invalidateCache();
        }
    }

    public void openArrowSelector(Player player) {
        EditingSession session = getSession(player);
        if (session != null) {
            session.mapEditor.openArrowSelector();
            player.sendMessage("§eArrow direction selector opened. Use /sylvboard arrow next/prev to browse, /sylvboard arrow confirm to select.");
        }
    }

    public void cycleArrowDirection(Player player, String direction) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isArrowSelectorOpen()) {
            if ("next".equalsIgnoreCase(direction)) {
                session.mapEditor.nextArrowDirection();
                player.sendMessage("§eSelected direction: " + session.mapEditor.getSelectedArrowDirection().getDisplayName());
            } else if ("prev".equalsIgnoreCase(direction)) {
                session.mapEditor.previousArrowDirection();
                player.sendMessage("§eSelected direction: " + session.mapEditor.getSelectedArrowDirection().getDisplayName());
            }
        }
    }

    public void confirmArrowDirection(Player player) {
        EditingSession session = getSession(player);
        if (session != null && session.mapEditor.isArrowSelectorOpen()) {
            WayfindingElement.ArrowDirection direction = session.mapEditor.getSelectedArrowDirection();
            session.mapEditor.closeArrowSelector();

            WayfindingElement arrow = new WayfindingElement(WayfindingElement.ElementType.ARROW, 50, 50);
            arrow.setData(direction.toString());
            session.board.addElement(arrow);
            plugin.getWayfindingManager().saveBoard(session.board);
            player.sendMessage("§aArrow pointing " + direction.getDisplayName() + " added");
            session.mapEditor.invalidateCache();
        }
    }
}

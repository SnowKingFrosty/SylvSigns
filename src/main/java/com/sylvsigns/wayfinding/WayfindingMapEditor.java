package com.sylvsigns.wayfinding;

import com.sylvsigns.SylvSigns;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.entity.Player;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class WayfindingMapEditor extends MapRenderer {
    private final WayfindingBoard board;
    private final SylvSigns plugin;
    private BufferedImage cachedImage;
    private WayfindingElement selectedElement;
    private int zoomLevel = 1;
    private int offsetX = 0;
    private int offsetY = 0;
    private boolean showAddItemMenu = false;
    private int selectedTypeIndex = 0;
    private boolean showLogoSelector = false;
    private int selectedLogoIndex = 0;
    private List<String> availableLogos;
    private boolean showArrowSelector = false;
    private int selectedArrowIndex = 0;
    
    // Property editing state
    private boolean editingPositionX = false;
    private boolean editingPositionY = false;
    private boolean editingDepth = false;
    private boolean editingScale = false;
    private double editingPositionXValue = 0.0;
    private double editingPositionYValue = 0.0;
    private int editingDepthValue = 0;
    private double editingScaleValue = 1.0;

    public WayfindingMapEditor(WayfindingBoard board, SylvSigns plugin) {
        this.board = board;
        this.plugin = plugin;
        this.availableLogos = loadAvailableLogos();
    }

    private List<String> loadAvailableLogos() {
        File logosDir = new File(plugin.getDataFolder(), "logos");
        if (!logosDir.exists()) {
            logosDir.mkdirs();
        }
        
        File[] logoFiles = logosDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".png"));
        if (logoFiles == null || logoFiles.length == 0) {
            return Arrays.asList("No logos", "available");
        }
        
        return Arrays.stream(logoFiles)
                .map(File::getName)
                .map(name -> name.substring(0, name.length() - 4))
                .sorted()
                .collect(Collectors.toList());
    }

    @Override
    public void render(MapView map, MapCanvas canvas, Player player) {
        cachedImage = renderBoard();
        canvas.drawImage(0, 0, cachedImage);
    }

    private BufferedImage renderBoard() {
        int mapWidth = 128;
        int mapHeight = 128;
        BufferedImage image = new BufferedImage(mapWidth, mapHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // White background
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, mapWidth, mapHeight);

        // Draw grid
        g2d.setColor(new Color(220, 220, 220));
        int gridSize = 16 / zoomLevel;
        for (int i = 0; i < mapWidth; i += gridSize) {
            g2d.drawLine(i, 0, i, mapHeight);
        }
        for (int i = 0; i < mapHeight; i += gridSize) {
            g2d.drawLine(0, i, mapWidth, i);
        }

        // Draw board boundary
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        int boardWidth = Math.min(board.getWidth() / zoomLevel, mapWidth - 10);
        int boardHeight = Math.min(board.getHeight() / zoomLevel, mapHeight - 25);
        g2d.drawRect(5, 20, boardWidth, boardHeight);

        // Draw title
        g2d.setFont(new Font("Arial", Font.BOLD, 10));
        g2d.setColor(Color.BLACK);
        g2d.drawString(board.getName() + " (" + board.getWidth() + "x" + board.getHeight() + ")", 5, 15);

        // Draw coordinates info
        g2d.setFont(new Font("Arial", Font.PLAIN, 7));
        g2d.drawString("Zoom: " + zoomLevel + "x", 5, mapHeight - 5);

        // Draw elements sorted by Z coordinate
        board.getElements().stream()
                .sorted((a, b) -> Integer.compare(a.getZ(), b.getZ()))
                .forEach(element -> drawElement(g2d, element, boardWidth, boardHeight));

        // Draw selected element highlight
        if (selectedElement != null) {
            drawSelectionHighlight(g2d, selectedElement, boardWidth, boardHeight);
            // Draw property controls for selected element
            drawPropertyControls(g2d, mapWidth, mapHeight);
        }

        // Draw "Add Item" button
        drawAddItemButton(g2d, mapWidth, mapHeight);

        // Draw type selector menu if open
        if (showAddItemMenu) {
            drawTypeSelector(g2d, mapWidth, mapHeight);
        }

        // Draw logo selector if open
        if (showLogoSelector) {
            drawLogoSelector(g2d, mapWidth, mapHeight);
        }

        // Draw arrow selector if open
        if (showArrowSelector) {
            drawArrowSelector(g2d, mapWidth, mapHeight);
        }

        g2d.dispose();
        return image;
    }

    private void drawPropertyControls(Graphics2D g2d, int mapWidth, int mapHeight) {
        int panelX = 5;
        int panelY = mapHeight - 95;
        int panelWidth = 115;
        int panelHeight = 90;

        // Background panel
        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(panelX, panelY, panelWidth, panelHeight);
        g2d.setColor(Color.BLACK);
        g2d.drawRect(panelX, panelY, panelWidth, panelHeight);

        // Title
        g2d.setFont(new Font("Arial", Font.BOLD, 7));
        g2d.drawString("Properties:", panelX + 3, panelY + 8);

        // Position X
        int lineY = panelY + 16;
        g2d.setFont(new Font("Arial", Font.PLAIN, 7));
        g2d.drawString("X: " + String.format("%.2f", selectedElement.getX() / 100.0), panelX + 3, lineY);
        if (editingPositionX) {
            g2d.setColor(new Color(100, 150, 255));
            g2d.fillRect(panelX + 1, lineY - 7, panelWidth - 2, 8);
            g2d.setColor(Color.BLACK);
        }

        // Position Y
        lineY += 10;
        g2d.drawString("Y: " + String.format("%.2f", selectedElement.getY() / 100.0), panelX + 3, lineY);
        if (editingPositionY) {
            g2d.setColor(new Color(100, 150, 255));
            g2d.fillRect(panelX + 1, lineY - 7, panelWidth - 2, 8);
            g2d.setColor(Color.BLACK);
        }

        // Depth
        lineY += 10;
        g2d.drawString("Z: " + selectedElement.getZ(), panelX + 3, lineY);
        if (editingDepth) {
            g2d.setColor(new Color(100, 150, 255));
            g2d.fillRect(panelX + 1, lineY - 7, panelWidth - 2, 8);
            g2d.setColor(Color.BLACK);
        }

        // Scale
        lineY += 10;
        g2d.drawString("Scale: " + String.format("%.2f", selectedElement.getScale()), panelX + 3, lineY);
        if (editingScale) {
            g2d.setColor(new Color(100, 150, 255));
            g2d.fillRect(panelX + 1, lineY - 7, panelWidth - 2, 8);
            g2d.setColor(Color.BLACK);
        }

        // Instruction text
        g2d.setFont(new Font("Arial", Font.PLAIN, 6));
        lineY += 10;
        g2d.drawString("Right-click to edit", panelX + 3, lineY);
    }

    private void drawAddItemButton(Graphics2D g2d, int mapWidth, int mapHeight) {
        int buttonX = mapWidth - 50;
        int buttonY = mapHeight - 20;
        int buttonWidth = 45;
        int buttonHeight = 15;

        g2d.setColor(new Color(100, 150, 255));
        g2d.fillRect(buttonX, buttonY, buttonWidth, buttonHeight);
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRect(buttonX, buttonY, buttonWidth, buttonHeight);

        g2d.setFont(new Font("Arial", Font.BOLD, 9));
        g2d.setColor(Color.WHITE);
        g2d.drawString("Add Item", buttonX + 5, buttonY + 11);
    }

    private void drawTypeSelector(Graphics2D g2d, int mapWidth, int mapHeight) {
        int menuX = mapWidth - 65;
        int menuY = 25;
        int menuWidth = 60;
        int itemHeight = 12;

        // Background
        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(menuX, menuY, menuWidth, itemHeight * 5 + 20);
        g2d.setColor(Color.BLACK);
        g2d.drawRect(menuX, menuY, menuWidth, itemHeight * 5 + 20);

        // Draw menu title
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("Select Type:", menuX + 3, menuY + 9);

        // Draw type options
        WayfindingElement.ElementType[] types = WayfindingElement.ElementType.values();
        for (int i = 0; i < types.length; i++) {
            int itemY = menuY + 12 + (i * itemHeight);
            WayfindingElement.ElementType type = types[i];

            // Highlight selected type
            if (i == selectedTypeIndex) {
                g2d.setColor(new Color(200, 200, 255));
                g2d.fillRect(menuX + 1, itemY, menuWidth - 2, itemHeight - 1);
            }

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.PLAIN, 8));
            g2d.drawString(type.getDisplayName(), menuX + 3, itemY + 9);
        }

        // Draw "Add" button
        int addButtonY = menuY + itemHeight * 5 + 5;
        g2d.setColor(new Color(100, 200, 100));
        g2d.fillRect(menuX + 2, addButtonY, menuWidth - 4, 12);
        g2d.setColor(Color.BLACK);
        g2d.drawRect(menuX + 2, addButtonY, menuWidth - 4, 12);
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("Add", menuX + 20, addButtonY + 9);
    }

    private void drawLogoSelector(Graphics2D g2d, int mapWidth, int mapHeight) {
        int menuX = 10;
        int menuY = 25;
        int menuWidth = 108;
        int itemHeight = 12;

        // Background
        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(menuX, menuY, menuWidth, itemHeight * 6 + 10);
        g2d.setColor(Color.BLACK);
        g2d.drawRect(menuX, menuY, menuWidth, itemHeight * 6 + 10);

        // Draw menu title
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("Select Logo:", menuX + 3, menuY + 9);

        // Draw logo options (show 5 at a time)
        int startIdx = Math.max(0, selectedLogoIndex - 2);
        int endIdx = Math.min(availableLogos.size(), startIdx + 5);
        
        for (int i = startIdx; i < endIdx; i++) {
            int itemY = menuY + 12 + ((i - startIdx) * itemHeight);
            String logo = availableLogos.get(i);

            // Highlight selected logo
            if (i == selectedLogoIndex) {
                g2d.setColor(new Color(100, 150, 255));
                g2d.fillRect(menuX + 1, itemY, menuWidth - 2, itemHeight - 1);
            }

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.PLAIN, 8));
            String displayName = logo.length() > 12 ? logo.substring(0, 12) + "..." : logo;
            g2d.drawString(displayName, menuX + 3, itemY + 9);
        }

        // Draw scroll indicators
        if (startIdx > 0) {
            g2d.setFont(new Font("Arial", Font.BOLD, 7));
            g2d.drawString("▲", menuX + menuWidth - 8, menuY + 9);
        }
        if (endIdx < availableLogos.size()) {
            g2d.setFont(new Font("Arial", Font.BOLD, 7));
            g2d.drawString("▼", menuX + menuWidth - 8, menuY + itemHeight * 6 + 5);
        }
    }

    private void drawArrowSelector(Graphics2D g2d, int mapWidth, int mapHeight) {
        int menuX = 10;
        int menuY = 25;
        int menuWidth = 108;
        int itemHeight = 12;

        // Background
        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(menuX, menuY, menuWidth, itemHeight * 6 + 10);
        g2d.setColor(Color.BLACK);
        g2d.drawRect(menuX, menuY, menuWidth, itemHeight * 6 + 10);

        // Draw menu title
        g2d.setFont(new Font("Arial", Font.BOLD, 8));
        g2d.drawString("Arrow Direction:", menuX + 3, menuY + 9);

        // Draw arrow direction options (show 5 at a time)
        int startIdx = Math.max(0, selectedArrowIndex - 2);
        int endIdx = Math.min(WayfindingElement.ArrowDirection.values().length, startIdx + 5);
        
        for (int i = startIdx; i < endIdx; i++) {
            int itemY = menuY + 12 + ((i - startIdx) * itemHeight);
            WayfindingElement.ArrowDirection direction = WayfindingElement.ArrowDirection.fromIndex(i);

            // Highlight selected direction
            if (i == selectedArrowIndex) {
                g2d.setColor(new Color(100, 150, 255));
                g2d.fillRect(menuX + 1, itemY, menuWidth - 2, itemHeight - 1);
            }

            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.PLAIN, 8));
            g2d.drawString(direction.getDisplayName(), menuX + 3, itemY + 9);
        }

        // Draw scroll indicators
        if (startIdx > 0) {
            g2d.setFont(new Font("Arial", Font.BOLD, 7));
            g2d.drawString("▲", menuX + menuWidth - 8, menuY + 9);
        }
        if (endIdx < WayfindingElement.ArrowDirection.values().length) {
            g2d.setFont(new Font("Arial", Font.BOLD, 7));
            g2d.drawString("▼", menuX + menuWidth - 8, menuY + itemHeight * 6 + 5);
        }
    }

    private void drawElement(Graphics2D g2d, WayfindingElement element, int boardWidth, int boardHeight) {
        int x = 5 + (element.getX() / zoomLevel);
        int y = 20 + (element.getY() / zoomLevel);

        // Clamp to board boundaries
        if (x < 5 || x > 5 + boardWidth || y < 20 || y > 20 + boardHeight) {
            return;
        }

        switch (element.getType()) {
            case ARROW:
                drawArrow(g2d, x, y, element.getData(), element.equals(selectedElement), element.getScale());
                break;
            case LINE_LOGO:
                drawLineLogo(g2d, x, y, element.getData(), element.equals(selectedElement), element.getScale());
                break;
            case EXIT:
                drawExit(g2d, x, y, element.getData(), element.equals(selectedElement), element.getScale());
                break;
            case PLATFORM:
                drawPlatform(g2d, x, y, element.getPlatformName(), element.equals(selectedElement), element.getScale());
                break;
        }
    }

    private void drawArrow(Graphics2D g2d, int x, int y, String direction, boolean selected, double scale) {
        int size = (int) (6 * scale);
        int halfSize = size / 2;

        // Parse direction or use UP as default
        WayfindingElement.ArrowDirection arrowDir;
        try {
            arrowDir = WayfindingElement.ArrowDirection.fromString(direction);
        } catch (Exception e) {
            arrowDir = WayfindingElement.ArrowDirection.UP;
        }

        // Calculate rotated triangle points based on direction
        int[] xPoints = new int[3];
        int[] yPoints = new int[3];

        // Base triangle points (pointing up)
        int px1 = 0, py1 = -halfSize;        // top point
        int px2 = -halfSize, py2 = halfSize;  // bottom-left
        int px3 = halfSize, py3 = halfSize;   // bottom-right

        // Rotate based on arrow direction
        double angle = getAngleForDirection(arrowDir);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        // Apply rotation
        xPoints[0] = x + (int)(px1 * cos - py1 * sin);
        yPoints[0] = y + (int)(px1 * sin + py1 * cos);
        xPoints[1] = x + (int)(px2 * cos - py2 * sin);
        yPoints[1] = y + (int)(px2 * sin + py2 * cos);
        xPoints[2] = x + (int)(px3 * cos - py3 * sin);
        yPoints[2] = y + (int)(px3 * sin + py3 * cos);

        // Black arrow
        g2d.setColor(Color.BLACK);
        g2d.fillPolygon(xPoints, yPoints, 3);

        // Yellow outline if selected
        if (selected) {
            g2d.setColor(Color.YELLOW);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawPolygon(xPoints, yPoints, 3);
        }
    }

    private double getAngleForDirection(WayfindingElement.ArrowDirection direction) {
        return switch (direction) {
            case UP -> 0;
            case UP_RIGHT -> Math.PI / 4;
            case RIGHT -> Math.PI / 2;
            case DOWN_RIGHT -> 3 * Math.PI / 4;
            case DOWN -> Math.PI;
            case DOWN_LEFT -> 5 * Math.PI / 4;
            case LEFT -> 3 * Math.PI / 2;
            case UP_LEFT -> 7 * Math.PI / 4;
        };
    }

    private void drawLineLogo(Graphics2D g2d, int x, int y, String logoName, boolean selected, double scale) {
        int size = (int) (10 * scale);

        // For now, draw a colored square (would be PNG in full implementation)
        g2d.setColor(new Color(100, 100, 255));
        g2d.fillRect(x, y, size, size);

        g2d.setColor(Color.BLACK);
        g2d.drawRect(x, y, size, size);

        // Draw logo text if it fits
        if (size > 8) {
            g2d.setFont(new Font("Arial", Font.BOLD, Math.max(6, size - 2)));
            g2d.setColor(Color.WHITE);
            String text = logoName.length() > 2 ? logoName.substring(0, 2) : logoName;
            g2d.drawString(text, x + 2, y + size - 2);
        }

        // Yellow outline if selected
        if (selected) {
            g2d.setColor(Color.YELLOW);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRect(x - 1, y - 1, size + 2, size + 2);
        }
    }

    private void drawExit(Graphics2D g2d, int x, int y, String exitInfo, boolean selected, double scale) {
        int width = (int) (12 * scale);
        int height = (int) (10 * scale);

        // Dark blue background
        g2d.setColor(new Color(25, 50, 150));
        g2d.fillRect(x, y, width, height);

        // White text
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, Math.max(6, height - 2)));
        g2d.drawString("E", x + 2, y + height - 1);

        g2d.setColor(new Color(25, 50, 150));
        g2d.drawRect(x, y, width, height);

        // Yellow outline if selected
        if (selected) {
            g2d.setColor(Color.YELLOW);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRect(x - 1, y - 1, width + 2, height + 2);
        }
    }

    private void drawPlatform(Graphics2D g2d, int x, int y, String platformName, boolean selected, double scale) {
        int width = (int) (14 * scale);
        int height = (int) (10 * scale);

        // Blue background
        g2d.setColor(new Color(100, 150, 255));
        g2d.fillRect(x, y, width, height);

        // White text
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, Math.max(6, height - 2)));
        String text = platformName.length() > 3 ? platformName.substring(0, 3) : platformName;
        int textX = x + (width - g2d.getFontMetrics().stringWidth(text)) / 2;
        g2d.drawString(text, textX, y + height - 1);

        g2d.setColor(new Color(100, 150, 255));
        g2d.drawRect(x, y, width, height);

        // Yellow outline if selected
        if (selected) {
            g2d.setColor(Color.YELLOW);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRect(x - 1, y - 1, width + 2, height + 2);
        }
    }

    private void drawSelectionHighlight(Graphics2D g2d, WayfindingElement element, int boardWidth, int boardHeight) {
        int x = 5 + (element.getX() / zoomLevel);
        int y = 20 + (element.getY() / zoomLevel);
        int size = (int) (15 * element.getScale());

        g2d.setColor(Color.YELLOW);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRect(x - 2, y - 2, size + 4, size + 4);
    }

    public WayfindingElement getElementAt(int mapX, int mapY, int boardWidth, int boardHeight) {
        for (WayfindingElement element : board.getElements()) {
            int elementX = 5 + (element.getX() / zoomLevel);
            int elementY = 20 + (element.getY() / zoomLevel);
            int size = (int) (15 * element.getScale());

            if (mapX >= elementX - 3 && mapX <= elementX + size &&
                    mapY >= elementY - 3 && mapY <= elementY + size) {
                return element;
            }
        }
        return null;
    }

    public boolean isAddItemButtonClicked(int mapX, int mapY) {
        int buttonX = 128 - 50;
        int buttonY = 128 - 20;
        int buttonWidth = 45;
        int buttonHeight = 15;

        return mapX >= buttonX && mapX <= buttonX + buttonWidth &&
                mapY >= buttonY && mapY <= buttonY + buttonHeight;
    }

    public WayfindingElement.ElementType getSelectedType() {
        return WayfindingElement.ElementType.values()[selectedTypeIndex];
    }

    public void setSelectedElement(WayfindingElement element) {
        this.selectedElement = element;
    }

    public WayfindingElement getSelectedElement() {
        return selectedElement;
    }

    public void invalidateCache() {
        cachedImage = null;
    }

    public void setZoom(int zoom) {
        this.zoomLevel = Math.max(1, Math.min(zoom, 4));
    }

    public int getZoom() {
        return zoomLevel;
    }

    public void toggleAddItemMenu() {
        showAddItemMenu = !showAddItemMenu;
        invalidateCache();
    }

    public boolean isAddItemMenuOpen() {
        return showAddItemMenu;
    }

    public void nextType() {
        selectedTypeIndex = (selectedTypeIndex + 1) % WayfindingElement.ElementType.values().length;
        invalidateCache();
    }

    public void previousType() {
        selectedTypeIndex = (selectedTypeIndex - 1 + WayfindingElement.ElementType.values().length) % WayfindingElement.ElementType.values().length;
        invalidateCache();
    }

    public int convertMapXToBoardX(int mapX) {
        return (mapX - 5) * zoomLevel;
    }

    public int convertMapYToBoardY(int mapY) {
        return (mapY - 20) * zoomLevel;
    }

    public void openLogoSelector() {
        showLogoSelector = true;
        selectedLogoIndex = 0;
        invalidateCache();
    }

    public void closeLogoSelector() {
        showLogoSelector = false;
        invalidateCache();
    }

    public boolean isLogoSelectorOpen() {
        return showLogoSelector;
    }

    public boolean isArrowSelectorOpen() {
        return showArrowSelector;
    }

    public void nextLogo() {
        if (selectedLogoIndex < availableLogos.size() - 1) {
            selectedLogoIndex++;
            invalidateCache();
        }
    }

    public void previousLogo() {
        if (selectedLogoIndex > 0) {
            selectedLogoIndex--;
            invalidateCache();
        }
    }

    public String getSelectedLogo() {
        if (availableLogos.isEmpty() || selectedLogoIndex >= availableLogos.size()) {
            return "default";
        }
        return availableLogos.get(selectedLogoIndex);
    }

    public void openArrowSelector() {
        showArrowSelector = true;
        selectedArrowIndex = 0;
        invalidateCache();
    }

    public void closeArrowSelector() {
        showArrowSelector = false;
        invalidateCache();
    }

    public void nextArrowDirection() {
        if (selectedArrowIndex < WayfindingElement.ArrowDirection.values().length - 1) {
            selectedArrowIndex++;
            invalidateCache();
        }
    }

    public void previousArrowDirection() {
        if (selectedArrowIndex > 0) {
            selectedArrowIndex--;
            invalidateCache();
        }
    }

    public WayfindingElement.ArrowDirection getSelectedArrowDirection() {
        return WayfindingElement.ArrowDirection.fromIndex(selectedArrowIndex);
    }

    public List<String> getAvailableLogos() {
        return availableLogos;
    }

    public void reloadLogos() {
        this.availableLogos = loadAvailableLogos();
        selectedLogoIndex = 0;
        invalidateCache();
    }

    // Property editing methods
    public void startEditPositionX(WayfindingElement element) {
        this.selectedElement = element;
        this.editingPositionX = true;
        this.editingPositionXValue = element.getX() / 100.0;
        invalidateCache();
    }

    public void startEditPositionY(WayfindingElement element) {
        this.selectedElement = element;
        this.editingPositionY = true;
        this.editingPositionYValue = element.getY() / 100.0;
        invalidateCache();
    }

    public void startEditDepth(WayfindingElement element) {
        this.selectedElement = element;
        this.editingDepth = true;
        this.editingDepthValue = element.getZ();
        invalidateCache();
    }

    public void startEditScale(WayfindingElement element) {
        this.selectedElement = element;
        this.editingScale = true;
        this.editingScaleValue = element.getScale();
        invalidateCache();
    }

    public void adjustPositionX(double delta) {
        if (editingPositionX && selectedElement != null) {
            editingPositionXValue += delta;
            selectedElement.setX((int)(editingPositionXValue * 100));
            invalidateCache();
        }
    }

    public void adjustPositionY(double delta) {
        if (editingPositionY && selectedElement != null) {
            editingPositionYValue += delta;
            selectedElement.setY((int)(editingPositionYValue * 100));
            invalidateCache();
        }
    }

    public void adjustDepth(int delta) {
        if (editingDepth && selectedElement != null) {
            editingDepthValue += delta;
            selectedElement.setZ(editingDepthValue);
            invalidateCache();
        }
    }

    public void adjustScale(double delta) {
        if (editingScale && selectedElement != null) {
            editingScaleValue += delta;
            editingScaleValue = Math.max(0.1, Math.min(5.0, editingScaleValue));
            selectedElement.setScale(editingScaleValue);
            invalidateCache();
        }
    }

    public void confirmPropertyEdit() {
        editingPositionX = false;
        editingPositionY = false;
        editingDepth = false;
        editingScale = false;
        if (selectedElement != null) {
            plugin.getWayfindingManager().saveBoard(board);
        }
        invalidateCache();
    }

    public boolean isEditingProperty() {
        return editingPositionX || editingPositionY || editingDepth || editingScale;
    }

    public int getTypeSelectAddButtonX() {
        return 128 - 65 + 2;
    }

    public int getTypeSelectAddButtonY() {
        return 25 + 12 * 5 + 5;
    }

    public int getTypeSelectAddButtonWidth() {
        return 60 - 4;
    }

    public int getTypeSelectAddButtonHeight() {
        return 12;
    }
}


package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.GlowItemFrame;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AdBoardManager {
    public static final int MAX_DIMENSION = 500;
    public static final int DEFAULT_MAX_TILES = 256;
    private static final int MAX_RENDERABLE_TILES = Integer.MAX_VALUE / (AdBoardRenderer.TILE * AdBoardRenderer.TILE);
    /** Update once per server tick (up to 20 frames/second during transitions). */
    private static final long TICK_INTERVAL = 1L;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".gif", ".bmp");

    private final SylvSigns plugin;
    private final File adsFolder;
    private final File dataFolder;
    private final NamespacedKey placementKey;
    private final NamespacedKey editorKey;
    private final Map<String, AdBoard> boards = new LinkedHashMap<>();
    private final Map<String, AdBoardRenderer> renderers = new HashMap<>();
    private final Map<AdBoard, Set<UUID>> previousViewers = new HashMap<>();
    private final boolean usePacketEvents;
    private BukkitTask tickerTask;

    public AdBoardManager(SylvSigns plugin) {
        this.plugin = plugin;
        this.adsFolder = new File(plugin.getDataFolder(), "ads");
        this.dataFolder = new File(plugin.getDataFolder(), "adboards");
        this.placementKey = new NamespacedKey(plugin, "adboard-placement");
        this.editorKey = new NamespacedKey(plugin, "adboard-editor");
        this.usePacketEvents = Bukkit.getPluginManager().isPluginEnabled("packetevents");
        if (!usePacketEvents) {
            plugin.getLogger().warning("PacketEvents is not enabled; ad board updates will use Bukkit map rendering.");
        }
        adsFolder.mkdirs();
        dataFolder.mkdirs();
    }

    public File getAdsFolder() {
        return adsFolder;
    }

    public List<String> listAdFiles() {
        File[] files = adsFolder.listFiles((dir, name) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            return IMAGE_EXTENSIONS.stream().anyMatch(lower::endsWith);
        });
        List<String> names = new ArrayList<>();
        if (files != null) {
            for (File f : files) {
                names.add(f.getName());
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public AdBoard getBoard(String id) {
        return boards.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<AdBoard> getAllBoards() {
        return boards.values();
    }

    public static boolean isValidId(String id) {
        return id.matches("[A-Za-z0-9_-]{1,32}");
    }

    public int getMaxTiles() {
        return getMaxTiles(plugin.getConfig());
    }

    static int getMaxTiles(ConfigurationSection config) {
        Object value = config.get("adboards.max-tiles");
        if (value == null) {
            return DEFAULT_MAX_TILES;
        }
        if (!(value instanceof Integer limit) || limit < 1 || limit > MAX_RENDERABLE_TILES) {
            throw new IllegalArgumentException("adboards.max-tiles must be a whole number between 1 and "
                    + MAX_RENDERABLE_TILES);
        }
        return limit;
    }

    /** Creates a board with freshly allocated tile maps. */
    public AdBoard createBoard(String id, int width, int height) {
        AdBoard board = new AdBoard(id, width, height);
        World world = Bukkit.getWorlds().get(0);
        AdBoardRenderer renderer = new AdBoardRenderer(plugin, board);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                MapView view = Bukkit.createMap(world);
                attachTile(view, renderer, x, y);
                board.getMapIds().add(view.getId());
            }
        }
        boards.put(id.toLowerCase(Locale.ROOT), board);
        renderers.put(id.toLowerCase(Locale.ROOT), renderer);
        save(board);
        return board;
    }

    private void attachTile(MapView view, AdBoardRenderer renderer, int x, int y) {
        view.getRenderers().forEach(view::removeRenderer);
        view.setTrackingPosition(false);
        view.setUnlimitedTracking(false);
        view.addRenderer(new AdTileRenderer(renderer, x, y));
    }

    public ItemStack createPlacementItem(AdBoard board) {
        MapView view = Bukkit.getMap(board.getMapIds().get(0));
        if (view == null) {
            throw new IllegalStateException("Missing map for ad board " + board.getId());
        }
        ItemStack item = mapItem(view, null);
        MapMeta meta = (MapMeta) item.getItemMeta();
        meta.getPersistentDataContainer().set(placementKey, PersistentDataType.STRING, board.getId());
        item.setItemMeta(meta);
        return item;
    }

    public AdBoard getPlacementBoard(ItemStack item) {
        if (item == null || item.getType() != Material.FILLED_MAP
                || !(item.getItemMeta() instanceof MapMeta meta)) {
            return null;
        }
        String boardId = meta.getPersistentDataContainer().get(placementKey, PersistentDataType.STRING);
        return boardId == null ? null : getBoard(boardId);
    }

    public ItemStack createEditorItem(AdBoard board) {
        return AdBoardEditorDisplay.createItem(plugin, board);
    }

    public void markEditorItem(ItemStack item) {
        var meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(editorKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
    }

    public boolean isEditorItem(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(editorKey, PersistentDataType.BYTE);
    }

    private ItemStack mapItem(MapView view, String name) {
        ItemStack item = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) item.getItemMeta();
        meta.setMapView(view);
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isAdMap(MapView view) {
        return getTileRenderer(view) != null || getEditorRenderer(view) != null;
    }

    public AdTileRenderer getTileRenderer(MapView view) {
        for (var r : view.getRenderers()) {
            if (r instanceof AdTileRenderer tile) {
                return tile;
            }
        }
        return null;
    }

    public AdBoardEditorRenderer getEditorRenderer(MapView view) {
        for (var r : view.getRenderers()) {
            if (r instanceof AdBoardEditorRenderer editor) {
                return editor;
            }
        }
        return null;
    }

    /** Spawns the item frame for a placed tile, glowing if the board is. */
    public void placeTile(AdBoard board, MapView view, org.bukkit.block.Block target, BlockFace face) {
        ItemStack display = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) display.getItemMeta();
        meta.setMapView(view);
        display.setItemMeta(meta);
        ItemFrame frame = spawnFrame(target.getRelative(face).getLocation(), board.isGlowing(), face, display);
        board.getFrames().add(frame.getUniqueId());
        save(board);
    }

    /** Places every tile as one aligned grid, anchored at the bottom-left block face. */
    public void placeBoard(AdBoard board, Block target, BlockFace face) {
        for (int y = 0; y < board.getHeight(); y++) {
            for (int x = 0; x < board.getWidth(); x++) {
                int index = y * board.getWidth() + x;
                MapView view = Bukkit.getMap(board.getMapIds().get(index));
                if (view == null) {
                    throw new IllegalStateException("Missing map " + index + " for ad board " + board.getId());
                }
                int[] offset = tileOffset(face, x, y, board.getHeight());
                Block support = target.getRelative(offset[0], offset[1], offset[2]);
                ItemStack display = new ItemStack(Material.FILLED_MAP);
                MapMeta meta = (MapMeta) display.getItemMeta();
                meta.setMapView(view);
                display.setItemMeta(meta);
                ItemFrame frame = spawnFrame(support.getRelative(face).getLocation(), board.isGlowing(), face, display);
                board.getFrames().add(frame.getUniqueId());
            }
        }
        save(board);
    }

    static int[] tileOffset(BlockFace face, int x, int y, int height) {
        int rightX = 0;
        int rightZ = 0;
        int downX = 0;
        int downY = -1;
        int downZ = 0;
        switch (face) {
            case NORTH -> rightX = -1;
            case SOUTH -> rightX = 1;
            case EAST -> rightZ = -1;
            case WEST -> rightZ = 1;
            case UP -> {
                rightX = 1;
                downY = 0;
                downZ = 1;
            }
            case DOWN -> {
                rightX = -1;
                downY = 0;
                downZ = -1;
            }
            default -> throw new IllegalArgumentException("Unsupported ad board placement face: " + face);
        }
        int rowOffset = y - (height - 1);
        return new int[] {rightX * x + downX * rowOffset, downY * rowOffset, rightZ * x + downZ * rowOffset};
    }

    private ItemFrame spawnFrame(org.bukkit.Location loc, boolean glow, BlockFace face, ItemStack item) {
        return glow ? spawnFrame(loc, GlowItemFrame.class, face, item) : spawnFrame(loc, ItemFrame.class, face, item);
    }

    private <T extends ItemFrame> T spawnFrame(org.bukkit.Location loc, Class<T> type, BlockFace face, ItemStack item) {
        java.util.function.Consumer<T> init = f -> {
            f.setFacingDirection(face, true);
            f.setVisible(false);
            f.setCustomName(null);
            f.setCustomNameVisible(false);
            f.setItem(item);
        };
        return loc.getWorld().spawn(loc, type, init);
    }

    public void forgetFrame(UUID frameId) {
        for (AdBoard board : boards.values()) {
            if (board.getFrames().remove(frameId)) {
                save(board);
            }
        }
    }

    /** Swaps already placed (loaded) frames to match the board's glow setting. */
    public void applyGlow(AdBoard board) {
        List<UUID> updated = new ArrayList<>();
        for (UUID uuid : board.getFrames()) {
            Entity entity = Bukkit.getEntity(uuid);
            if (!(entity instanceof ItemFrame old) || (old instanceof GlowItemFrame) == board.isGlowing()) {
                updated.add(uuid);
                continue;
            }
            var loc = old.getLocation();
            BlockFace face = old.getAttachedFace().getOppositeFace();
            ItemStack item = old.getItem();
            old.remove();
            ItemFrame replacement = spawnFrame(loc, board.isGlowing(), face, item);
            updated.add(replacement.getUniqueId());
        }
        board.getFrames().clear();
        board.getFrames().addAll(updated);
        save(board);
    }

    public void save(AdBoard board) {
        AdBoardRenderer renderer = renderers.get(board.getId().toLowerCase(Locale.ROOT));
        if (renderer != null) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, renderer::prewarm);
        }
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("id", board.getId());
        yml.set("width", board.getWidth());
        yml.set("height", board.getHeight());
        yml.set("glowing", board.isGlowing());
        yml.set("maps", board.getMapIds());
        List<Map<String, Object>> slides = new ArrayList<>();
        for (AdSlide s : board.getSlides()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("file", s.getFile());
            m.put("seconds", s.getSeconds());
            slides.add(m);
        }
        yml.set("slides", slides);
        List<String> frames = new ArrayList<>();
        board.getFrames().forEach(u -> frames.add(u.toString()));
        yml.set("frames", frames);
        try {
            yml.save(new File(dataFolder, board.getId().toLowerCase(Locale.ROOT) + ".yml"));
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save ad board " + board.getId() + ": " + e.getMessage());
        }
    }

    /**
     * Starts the slideshow clock. Item frames only refresh their maps every 10 ticks on their own, so while a
     * board is mid-transition the new frame is pushed directly to every player who can see one of its frames.
     */
    public void startTicker() {
        if (tickerTask != null) {
            return;
        }
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickBoards, 1L, TICK_INTERVAL);
    }

    private void tickBoards() {
        long now = System.currentTimeMillis();
        for (AdBoardRenderer renderer : renderers.values()) {
            boolean changed = renderer.tick(now);
            AdBoard board = renderer.getBoard();
            Set<Player> viewers = viewersOf(board);
            Set<UUID> previous = previousViewers.getOrDefault(board, Collections.emptySet());
            Set<UUID> current = new HashSet<>();
            for (Player viewer : viewers) {
                current.add(viewer.getUniqueId());
            }
            if (current.isEmpty()) {
                previousViewers.remove(board);
            } else {
                previousViewers.put(board, current);
            }
            if (!changed) {
                viewers.removeIf(player -> previous.contains(player.getUniqueId()));
            }
            if (viewers.isEmpty()) {
                continue;
            }
            byte[] frame = usePacketEvents ? renderer.getFrame() : null;
            List<Integer> mapIds = board.getMapIds();
            for (int i = 0; i < mapIds.size(); i++) {
                int id = mapIds.get(i);
                MapView view = Bukkit.getMap(id);
                if (view == null) {
                    continue;
                }
                if (usePacketEvents) {
                    byte[] tile = AdBoardFrame.copyTile(frame, renderer.getStride(),
                            i % board.getWidth(), i / board.getWidth());
                    AdBoardPacketSender.send(view, tile, viewers);
                } else {
                    for (Player player : viewers) {
                        player.sendMap(view);
                    }
                }
            }
        }
    }

    private Set<Player> viewersOf(AdBoard board) {
        Set<Player> viewers = new HashSet<>();
        for (UUID uuid : board.getFrames()) {
            if (Bukkit.getEntity(uuid) instanceof ItemFrame frame) {
                viewers.addAll(frame.getTrackedBy());
            }
        }
        return viewers;
    }

    /** Loads boards and re-attaches renderers, which Bukkit does not persist across restarts. */
    public void loadAll() {
        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            try {
                YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
                AdBoard board = new AdBoard(yml.getString("id"), yml.getInt("width"), yml.getInt("height"));
                board.setGlowing(yml.getBoolean("glowing"));
                board.getMapIds().addAll(yml.getIntegerList("maps"));
                for (Map<?, ?> m : yml.getMapList("slides")) {
                    board.getSlides().add(new AdSlide(String.valueOf(m.get("file")),
                            m.get("seconds") instanceof Number n ? n.intValue() : 5));
                }
                for (String s : yml.getStringList("frames")) {
                    board.getFrames().add(UUID.fromString(s));
                }
                AdBoardRenderer renderer = new AdBoardRenderer(plugin, board);
                for (int i = 0; i < board.getMapIds().size(); i++) {
                    MapView view = Bukkit.getMap(board.getMapIds().get(i));
                    if (view != null) {
                        attachTile(view, renderer, i % board.getWidth(), i / board.getWidth());
                    }
                }
                String key = board.getId().toLowerCase(Locale.ROOT);
                boards.put(key, board);
                renderers.put(key, renderer);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load ad board " + file.getName() + ": " + e.getMessage());
            }
        }
    }
}

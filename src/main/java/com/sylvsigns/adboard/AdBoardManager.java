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
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AdBoardManager implements Listener {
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
    private final Map<AdBoard, BoardPlayback> playback = new LinkedHashMap<>();
    private final List<AdBoard> scheduledBoards = new ArrayList<>();
    private final Map<AdBoard, Integer> installedVersions = new HashMap<>();
    private final Map<AdBoard, List<MapView>> tileViews = new HashMap<>();
    private final Map<AdBoard, LoadRequest> pendingLoads = new LinkedHashMap<>();
    private final AdBoardPlaybackSettings settings;
    private final Object saveLock = new Object();
    private final boolean usePacketEvents;
    private boolean preparing;
    private volatile LoadResult readyLoad;
    private volatile boolean closed;
    private long cachedBytes;
    private long tick;
    private int nextBoard;
    private BukkitTask preparationTask;
    private BukkitTask tickerTask;

    public AdBoardManager(SylvSigns plugin) {
        this.plugin = plugin;
        this.adsFolder = new File(plugin.getDataFolder(), "ads");
        this.dataFolder = new File(plugin.getDataFolder(), "adboards");
        this.placementKey = new NamespacedKey(plugin, "adboard-placement");
        this.editorKey = new NamespacedKey(plugin, "adboard-editor");
        this.settings = AdBoardPlaybackSettings.read(plugin.getConfig());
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
        List<MapView> views = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                MapView view = Bukkit.createMap(world);
                attachTile(view, renderer, x, y);
                views.add(view);
                board.getMapIds().add(view.getId());
            }
        }
        boards.put(id.toLowerCase(Locale.ROOT), board);
        renderers.put(id.toLowerCase(Locale.ROOT), renderer);
        tileViews.put(board, views);
        playback.put(board, new BoardPlayback());
        scheduledBoards.add(board);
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
        queueLoad(board, boardYaml(board));
    }

    private static YamlConfiguration boardYaml(AdBoard board) {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("id", board.getId());
        yml.set("width", board.getWidth());
        yml.set("height", board.getHeight());
        yml.set("glowing", board.isGlowing());
        yml.set("maps", List.copyOf(board.getMapIds()));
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
        return yml;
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
        acceptLoad();
        startNextLoad();
        tick++;
        long now = System.nanoTime();
        int count = Math.min(settings.boardsPerTick(), scheduledBoards.size());
        for (int i = 0; i < count; i++) {
            AdBoard board = scheduledBoards.get(nextBoard++ % scheduledBoards.size());
            BoardPlayback state = playback.get(board);
            if (tick >= state.nextViewerCheck) {
                refreshViewers(board, state);
                state.nextViewerCheck = tick + 10;
            }
            if (state.viewers.isEmpty()) {
                state.clock.advance(now / 1_000_000, false);
                continue;
            }
            AdBoardRenderer renderer = renderers.get(board.getId().toLowerCase(Locale.ROOT));
            if (renderer.animation() == null || now < state.nextUpdate) {
                continue;
            }
            long interval = 1_000_000_000L / settings.maxFps();
            state.nextUpdate = state.nextUpdate == 0 ? now + interval
                    : state.nextUpdate + ((now - state.nextUpdate) / interval + 1) * interval;
            AdBoardAnimation.Frame frame = renderer.selectFrame(state.clock.advance(now / 1_000_000, true));
            sendFrame(board, renderer.animation(), frame, state);
        }
        if (nextBoard > 1_000_000) {
            nextBoard = 0;
        }
    }

    private static final class BoardPlayback {
        AdBoardPlayback clock = new AdBoardPlayback();
        final Map<UUID, Viewer> viewers = new HashMap<>();
        long nextViewerCheck;
        long nextUpdate;
    }

    private static final class Viewer {
        final Player player;
        AdBoardAnimation.Frame previous;

        Viewer(Player player) {
            this.player = player;
        }
    }

    private void refreshViewers(AdBoard board, BoardPlayback state) {
        Set<Player> current = viewersOf(board);
        Set<UUID> ids = new HashSet<>();
        for (Player player : current) {
            UUID id = player.getUniqueId();
            ids.add(id);
            Viewer viewer = state.viewers.get(id);
            if (viewer == null || viewer.player != player) {
                state.viewers.put(id, new Viewer(player));
                state.nextUpdate = 0;
            }
        }
        state.viewers.keySet().retainAll(ids);
    }

    private void sendFrame(AdBoard board, AdBoardAnimation animation, AdBoardAnimation.Frame frame,
                           BoardPlayback state) {
        List<MapView> views = tileViews.get(board);
        for (Viewer viewer : state.viewers.values()) {
            if (!viewer.player.isOnline() || viewer.previous == frame) {
                continue;
            }
            for (int i = 0; i < views.size(); i++) {
                MapView view = views.get(i);
                AdBoardAnimation.Tile tile = frame.tiles().get(i);
                AdBoardFrame.Patch patch = tile.full();
                if (viewer.previous != null) {
                    if (viewer.previous.tiles().get(i).pixels() == tile.pixels()) {
                        continue;
                    }
                    if (animation.follows(viewer.previous.index(), frame.index())) {
                        patch = tile.difference();
                    }
                }
                if (patch != null) {
                    if (usePacketEvents) {
                        AdBoardPacketSender.send(view, patch, viewer.player);
                    } else {
                        viewer.player.sendMap(view);
                    }
                }
            }
            viewer.previous = frame;
        }
    }

    private Set<Player> viewersOf(AdBoard board) {
        Set<Player> viewers = new HashSet<>();
        double distanceSquared = settings.viewingDistance() * settings.viewingDistance();
        for (UUID uuid : board.getFrames()) {
            if (Bukkit.getEntity(uuid) instanceof ItemFrame frame) {
                var location = frame.getLocation();
                for (Player player : frame.getTrackedBy()) {
                    if (!viewers.contains(player) && player.isOnline() && player.getWorld().equals(location.getWorld())
                            && player.getLocation().distanceSquared(location) <= distanceSquared) {
                        viewers.add(player);
                    }
                }
            }
        }
        return viewers;
    }

    private record LoadRequest(String id, int version, int width, int height, List<AdSlide> slides,
                               YamlConfiguration save) {
    }

    private record LoadResult(AdBoard board, LoadRequest request, AdBoardAnimation animation, Exception failure) {
    }

    private void queueLoad(AdBoard board, YamlConfiguration save) {
        List<AdSlide> slides = board.getSlides().stream()
                .map(slide -> new AdSlide(slide.getFile(), slide.getSeconds())).toList();
        pendingLoads.put(board, new LoadRequest(board.getId(), board.getVersion(), board.getWidth(),
                board.getHeight(), slides, save));
    }

    private void startNextLoad() {
        if (preparing || pendingLoads.isEmpty() || closed) {
            return;
        }
        var entry = pendingLoads.entrySet().iterator().next();
        AdBoard board = entry.getKey();
        LoadRequest request = entry.getValue();
        pendingLoads.remove(board);
        boolean prepare = !Objects.equals(installedVersions.get(board), request.version());
        AdBoardRenderer renderer = renderers.get(board.getId().toLowerCase(Locale.ROOT));
        if (prepare && renderer.animation() != null) {
            cachedBytes -= renderer.animation().bytes();
            renderer.clear();
            installedVersions.remove(board);
            playback.get(board).viewers.values().forEach(viewer -> viewer.previous = null);
        }
        long budget = settings.cacheBytes() - cachedBytes;
        preparing = true;
        preparationTask = Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            AdBoardAnimation animation = null;
            Exception failure = null;
            try {
                if (request.save() != null) {
                    synchronized (saveLock) {
                        if (!closed) {
                            request.save().save(new File(dataFolder, request.id().toLowerCase(Locale.ROOT) + ".yml"));
                        }
                    }
                }
                if (prepare) {
                    animation = new AdBoardAnimationBuilder(request.width(), request.height(), settings.maxFps(), budget)
                            .build(adsFolder, request.slides());
                }
            } catch (IOException | RuntimeException e) {
                failure = e;
            }
            if (!closed) {
                readyLoad = new LoadResult(board, request, animation, failure);
            }
        });
    }

    private void acceptLoad() {
        LoadResult result = readyLoad;
        if (result == null) {
            return;
        }
        readyLoad = null;
        preparing = false;
        if (result.failure() != null) {
            String message = "Failed to prepare/save ad board " + result.request().id() + ": "
                    + result.failure().getMessage();
            plugin.getLogger().log(java.util.logging.Level.SEVERE, message, result.failure());
            for (Viewer viewer : playback.get(result.board()).viewers.values()) {
                viewer.player.sendMessage("§c" + message);
            }
            return;
        }
        if (result.animation() != null && result.board().getVersion() == result.request().version()) {
            AdBoardRenderer renderer = renderers.get(result.request().id().toLowerCase(Locale.ROOT));
            renderer.install(result.animation());
            cachedBytes += result.animation().bytes();
            installedVersions.put(result.board(), result.request().version());
            BoardPlayback state = playback.get(result.board());
            state.clock = new AdBoardPlayback();
            state.nextUpdate = 0;
            state.viewers.values().forEach(viewer -> viewer.previous = null);
        }
    }

    public void resynchronize(UUID playerId) {
        for (BoardPlayback state : playback.values()) {
            state.viewers.remove(playerId);
            state.nextViewerCheck = 0;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        resynchronize(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        resynchronize(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        resynchronize(event.getPlayer().getUniqueId());
    }

    public void stop() {
        closed = true;
        if (tickerTask != null) {
            tickerTask.cancel();
        }
        if (preparationTask != null) {
            preparationTask.cancel();
        }
        // Serialize final state at shutdown so queued or older async writes cannot lose the latest edits.
        synchronized (saveLock) {
            for (AdBoard board : boards.values()) {
                try {
                    boardYaml(board).save(new File(dataFolder, board.getId().toLowerCase(Locale.ROOT) + ".yml"));
                } catch (IOException e) {
                    plugin.getLogger().log(java.util.logging.Level.SEVERE,
                            "Failed to save ad board " + board.getId() + " at shutdown", e);
                }
            }
        }
        pendingLoads.clear();
        readyLoad = null;
        renderers.values().forEach(AdBoardRenderer::clear);
        playback.clear();
        scheduledBoards.clear();
        cachedBytes = 0;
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
                if (board.getWidth() < 1 || board.getHeight() < 1
                        || board.getMapIds().size() != (long) board.getWidth() * board.getHeight()) {
                    throw new IllegalArgumentException("Board dimensions do not match its saved tile maps");
                }
                AdBoardRenderer renderer = new AdBoardRenderer(plugin, board);
                List<MapView> views = new ArrayList<>();
                for (int i = 0; i < board.getMapIds().size(); i++) {
                    MapView view = Bukkit.getMap(board.getMapIds().get(i));
                    if (view == null) {
                        throw new IllegalArgumentException("Missing map " + board.getMapIds().get(i));
                    }
                    views.add(view);
                }
                for (int i = 0; i < views.size(); i++) {
                    attachTile(views.get(i), renderer, i % board.getWidth(), i / board.getWidth());
                }
                String key = board.getId().toLowerCase(Locale.ROOT);
                boards.put(key, board);
                renderers.put(key, renderer);
                tileViews.put(board, views);
                playback.put(board, new BoardPlayback());
                scheduledBoards.add(board);
                queueLoad(board, null);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to load ad board " + file.getName() + ": " + e.getMessage());
            }
        }
    }
}

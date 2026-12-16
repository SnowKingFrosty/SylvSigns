package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.GlowItemFrame;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AdBoardManager {
    public static final int MAX_DIMENSION = 500;
    public static final int MAX_TILES = 64;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".gif", ".bmp");

    private final SylvSigns plugin;
    private final File adsFolder;
    private final File dataFolder;
    private final Map<String, AdBoard> boards = new LinkedHashMap<>();
    private final Map<String, AdBoardRenderer> renderers = new HashMap<>();

    public AdBoardManager(SylvSigns plugin) {
        this.plugin = plugin;
        this.adsFolder = new File(plugin.getDataFolder(), "ads");
        this.dataFolder = new File(plugin.getDataFolder(), "adboards");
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

    public List<ItemStack> createTileItems(AdBoard board) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < board.getMapIds().size(); i++) {
            MapView view = Bukkit.getMap(board.getMapIds().get(i));
            if (view == null) {
                continue;
            }
            items.add(mapItem(view, "§bAdBoard " + board.getId() + " [" + (i % board.getWidth() + 1) + ","
                    + (i / board.getWidth() + 1) + "]"));
        }
        return items;
    }

    public ItemStack createEditorItem(AdBoard board) {
        MapView view = Bukkit.createMap(Bukkit.getWorlds().get(0));
        view.getRenderers().forEach(view::removeRenderer);
        view.addRenderer(new AdBoardEditorRenderer(plugin, board));
        return mapItem(view, "§6AdBoard Editor: " + board.getId());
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

    private ItemFrame spawnFrame(org.bukkit.Location loc, boolean glow, BlockFace face, ItemStack item) {
        return glow ? spawnFrame(loc, GlowItemFrame.class, face, item) : spawnFrame(loc, ItemFrame.class, face, item);
    }

    private <T extends ItemFrame> T spawnFrame(org.bukkit.Location loc, Class<T> type, BlockFace face, ItemStack item) {
        java.util.function.Consumer<T> init = f -> {
            f.setFacingDirection(face, true);
            f.setVisible(false);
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

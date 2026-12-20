package com.sylvsigns.signs;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class StationSignManager {
    private final SylvSigns plugin;
    private final File folder;
    private final Map<String, SavedSign> signs = new HashMap<>();
    private boolean loaded;

    private record SavedSign(String name, List<MapView> maps) {
    }

    public StationSignManager(SylvSigns plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "station-signs");
    }

    public void ensureNameAvailable(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Station sign name must not be empty");
        }
        if (!loaded) {
            throw new IllegalStateException("Station signs are still loading; try again next tick");
        }
        if (signs.containsKey(name.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Station sign '" + name + "' already exists; use /sylvboard get " + name);
        }
    }

    void save(String name, String text, SignStyle style, BufferedImage image, List<MapView> maps)
            throws IOException {
        ensureNameAvailable(name);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", png)) {
            throw new IOException("Cannot encode station sign artwork");
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", name);
        yaml.set("text", text);
        yaml.set("style", style.name());
        yaml.set("maps", maps.stream().map(MapView::getId).toList());
        yaml.set("artwork", Base64.getEncoder().encodeToString(png.toByteArray()));
        Files.createDirectories(folder.toPath());
        var temporary = Files.createTempFile(folder.toPath(), "station-", ".tmp");
        try {
            yaml.save(temporary.toFile());
            var destination = new File(folder, maps.get(0).getId() + ".yml").toPath();
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        signs.put(name.toLowerCase(Locale.ROOT), new SavedSign(name, List.copyOf(maps)));
    }

    public ItemStack getPlacementItem(String name) {
        if (!loaded) {
            throw new IllegalStateException("Station signs are still loading; try again next tick");
        }
        SavedSign sign = signs.get(name.toLowerCase(Locale.ROOT));
        return sign == null ? null : placementItem(sign.name(), sign.maps());
    }

    ItemStack placementItem(String name, List<MapView> maps) {
        ItemStack item = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) item.getItemMeta();
        meta.setMapView(maps.get(0));
        meta.setDisplayName(name);
        meta.getPersistentDataContainer().set(StyledSign.placementKey(plugin),
                PersistentDataType.INTEGER_ARRAY, maps.stream().mapToInt(MapView::getId).toArray());
        item.setItemMeta(meta);
        return item;
    }

    public void loadAll() {
        if (loaded) {
            return;
        }
        try {
            Files.createDirectories(folder.toPath());
            File[] files = folder.listFiles((directory, name) -> name.endsWith(".yml"));
            if (files == null) {
                throw new IOException("Cannot list station sign save directory");
            }
            for (File file : files) {
                try {
                    YamlConfiguration yaml = new YamlConfiguration();
                    yaml.load(file);
                    String name = yaml.getString("name");
                    List<Integer> ids = yaml.getIntegerList("maps");
                    if (name == null || name.isBlank() || ids.size() != StyledSign.TILE_COUNT
                            || ids.stream().anyMatch(id -> id < 0)
                            || ids.stream().distinct().count() != StyledSign.TILE_COUNT
                            || signs.containsKey(name.toLowerCase(Locale.ROOT))) {
                        throw new IOException("Invalid or duplicate station sign name/map IDs");
                    }
                    String artwork = yaml.getString("artwork");
                    if (artwork == null) {
                        throw new IOException("Station sign artwork is missing");
                    }
                    BufferedImage image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(artwork)));
                    if (image == null || image.getWidth() != StyledSign.TILE_SIZE * StyledSign.TILE_COUNT
                            || image.getHeight() != StyledSign.TILE_SIZE) {
                        throw new IOException("Station sign artwork must be 384x128 pixels");
                    }
                    List<MapView> maps = ids.stream().map(id -> {
                        MapView view = Bukkit.getMap(id);
                        if (view == null) {
                            throw new IllegalStateException("Missing station sign map " + id);
                        }
                        return view;
                    }).toList();
                    for (int tile = 0; tile < maps.size(); tile++) {
                        StyledSign.attachTexture(maps.get(tile),
                                image.getSubimage(tile * StyledSign.TILE_SIZE, 0,
                                        StyledSign.TILE_SIZE, StyledSign.TILE_SIZE));
                    }
                    signs.put(name.toLowerCase(Locale.ROOT), new SavedSign(name, maps));
                } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to restore station sign " + file.getName(), e);
                }
            }
            loaded = true;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize station sign persistence", e);
        }
    }
}

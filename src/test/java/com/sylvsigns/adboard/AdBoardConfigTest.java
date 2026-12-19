package com.sylvsigns.adboard;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdBoardConfigTest {
    @Test
    void defaultsExistingConfigurationsTo256Maps() {
        assertEquals(256, AdBoardManager.getMaxTiles(new YamlConfiguration()));
    }

    @Test
    void readsCustomLimit() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("adboards.max-tiles", 512);
        assertEquals(512, AdBoardManager.getMaxTiles(config));
    }

    @Test
    void rejectsInvalidLimits() {
        YamlConfiguration config = new YamlConfiguration();
        for (Object value : new Object[] {0, -1, 131072, "512", 2.5}) {
            config.set("adboards.max-tiles", value);
            assertThrows(IllegalArgumentException.class, () -> AdBoardManager.getMaxTiles(config),
                    String.valueOf(value));
        }
    }

    @Test
    void readsPlaybackDefaultsAndCustomSettings() {
        YamlConfiguration config = new YamlConfiguration();
        assertEquals(new AdBoardPlaybackSettings(20, 64, 256 * 1024L * 1024L, 4),
                AdBoardPlaybackSettings.read(config));
        config.set("adboards.max-fps", 8);
        config.set("adboards.viewing-distance", 32.5);
        config.set("adboards.max-cache-mb", 64);
        config.set("adboards.boards-per-tick", 2);
        assertEquals(new AdBoardPlaybackSettings(8, 32.5, 64 * 1024L * 1024L, 2),
                AdBoardPlaybackSettings.read(config));
    }

    @Test
    void rejectsInvalidPlaybackSettings() {
        for (String key : new String[] {"max-fps", "max-cache-mb", "boards-per-tick"}) {
            for (Object value : new Object[] {0, -1, 1025, "5", 1.5}) {
                YamlConfiguration config = new YamlConfiguration();
                config.set("adboards." + key, value);
                assertThrows(IllegalArgumentException.class, () -> AdBoardPlaybackSettings.read(config), key);
            }
        }
        for (Object value : new Object[] {0, 257, Double.NaN, Double.POSITIVE_INFINITY, "64"}) {
            YamlConfiguration config = new YamlConfiguration();
            config.set("adboards.viewing-distance", value);
            assertThrows(IllegalArgumentException.class, () -> AdBoardPlaybackSettings.read(config));
        }
    }
}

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
}

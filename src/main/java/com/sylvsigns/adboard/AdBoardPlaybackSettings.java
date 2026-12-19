package com.sylvsigns.adboard;

import org.bukkit.configuration.ConfigurationSection;

record AdBoardPlaybackSettings(int maxFps, double viewingDistance, long cacheBytes, int boardsPerTick) {
    static AdBoardPlaybackSettings read(ConfigurationSection config) {
        int fps = integer(config, "adboards.max-fps", 20, 1, 20);
        int cacheMb = integer(config, "adboards.max-cache-mb", 256, 1, 1024);
        int boards = integer(config, "adboards.boards-per-tick", 4, 1, 64);
        Object distanceValue = config.get("adboards.viewing-distance", 64);
        if (!(distanceValue instanceof Number number) || !Double.isFinite(number.doubleValue())
                || number.doubleValue() < 1 || number.doubleValue() > 256) {
            throw new IllegalArgumentException("adboards.viewing-distance must be between 1 and 256");
        }
        return new AdBoardPlaybackSettings(fps, number.doubleValue(), cacheMb * 1024L * 1024L, boards);
    }

    private static int integer(ConfigurationSection config, String key, int fallback, int min, int max) {
        Object value = config.get(key, fallback);
        if (!(value instanceof Integer integer) || integer < min || integer > max) {
            throw new IllegalArgumentException(key + " must be a whole number between " + min + " and " + max);
        }
        return integer;
    }
}

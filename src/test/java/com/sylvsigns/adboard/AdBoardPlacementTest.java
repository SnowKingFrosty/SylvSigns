package com.sylvsigns.adboard;

import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdBoardPlacementTest {
    @Test
    void clickedBlockIsBottomLeftOnEveryFace() {
        for (BlockFace face : new BlockFace[] {
                BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST,
                BlockFace.WEST, BlockFace.UP, BlockFace.DOWN
        }) {
            assertArrayEquals(new int[] {0, 0, 0}, AdBoardManager.tileOffset(face, 0, 1, 2), face.name());
        }
    }

    @Test
    void tilesExtendRightAndUpFromAnchor() {
        assertArrayEquals(new int[] {-2, 1, 0}, AdBoardManager.tileOffset(BlockFace.NORTH, 2, 0, 2));
        assertArrayEquals(new int[] {2, 1, 0}, AdBoardManager.tileOffset(BlockFace.SOUTH, 2, 0, 2));
        assertArrayEquals(new int[] {0, 1, -2}, AdBoardManager.tileOffset(BlockFace.EAST, 2, 0, 2));
        assertArrayEquals(new int[] {0, 1, 2}, AdBoardManager.tileOffset(BlockFace.WEST, 2, 0, 2));
        assertArrayEquals(new int[] {2, 0, -1}, AdBoardManager.tileOffset(BlockFace.UP, 2, 0, 2));
        assertArrayEquals(new int[] {-2, 0, 1}, AdBoardManager.tileOffset(BlockFace.DOWN, 2, 0, 2));
    }

    @Test
    void rejectsUnsupportedFace() {
        assertThrows(IllegalArgumentException.class, () -> AdBoardManager.tileOffset(BlockFace.SELF, 0, 0, 1));
    }
}

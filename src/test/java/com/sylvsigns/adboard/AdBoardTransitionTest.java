package com.sylvsigns.adboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdBoardTransitionTest {
    @Test
    void scrollsCompleteRowsUpOnNonSquareBoards() {
        byte[] current = {1, 2, 3, 4, 5, 6};
        byte[] next = {7, 8, 9, 10, 11, 12};
        byte[] output = new byte[6];

        AdBoardTransition.scrollUp(current, next, output, 2, 3, 0);
        assertArrayEquals(current, output);
        AdBoardTransition.scrollUp(current, next, output, 2, 3, 1);
        assertArrayEquals(new byte[] {3, 4, 5, 6, 7, 8}, output);
        AdBoardTransition.scrollUp(current, next, output, 2, 3, 2);
        assertArrayEquals(new byte[] {5, 6, 7, 8, 9, 10}, output);
        AdBoardTransition.scrollUp(current, next, output, 2, 3, 3);
        assertArrayEquals(next, output);
    }

    @Test
    void transitionOffsetUsesBoardHeightAndExistingEasing() {
        assertEquals(0, AdBoardTransition.offset(0, 384));
        assertEquals(60, AdBoardTransition.offset(0.25, 384));
        assertEquals(192, AdBoardTransition.offset(0.5, 384));
        assertEquals(324, AdBoardTransition.offset(0.75, 384));
        assertEquals(384, AdBoardTransition.offset(1, 384));
    }
}

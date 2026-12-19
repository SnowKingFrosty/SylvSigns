package com.sylvsigns.adboard;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMapData;
import org.bukkit.entity.Player;
import org.bukkit.map.MapView;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdBoardPacketSenderTest {
    @AfterEach
    void clearPacketEventsApi() {
        PacketEvents.setAPI(null);
    }

    @Test
    void sendsMapIdAndTilePixelsToEveryViewer() {
        PacketEventsAPI<?> api = mock(PacketEventsAPI.class);
        ServerManager server = mock(ServerManager.class);
        PlayerManager players = mock(PlayerManager.class);
        when(api.getServerManager()).thenReturn(server);
        when(server.getVersion()).thenReturn(ServerVersion.V_1_20_4);
        when(api.getPlayerManager()).thenReturn(players);
        PacketEvents.setAPI(api);

        MapView view = mock(MapView.class);
        when(view.getId()).thenReturn(42);
        when(view.getScale()).thenReturn(MapView.Scale.NORMAL);
        when(view.isLocked()).thenReturn(true);
        Player first = mock(Player.class);
        Player second = mock(Player.class);
        byte[] pixels = new byte[128 * 128];
        pixels[127] = 45;
        pixels[pixels.length - 1] = 76;

        AdBoardPacketSender.send(view, pixels, Set.of(first, second));

        ArgumentCaptor<WrapperPlayServerMapData> firstPacket =
                ArgumentCaptor.forClass(WrapperPlayServerMapData.class);
        ArgumentCaptor<WrapperPlayServerMapData> secondPacket =
                ArgumentCaptor.forClass(WrapperPlayServerMapData.class);
        verify(players).sendPacket(org.mockito.ArgumentMatchers.eq(first), firstPacket.capture());
        verify(players).sendPacket(org.mockito.ArgumentMatchers.eq(second), secondPacket.capture());
        for (WrapperPlayServerMapData packet : new WrapperPlayServerMapData[] {
                firstPacket.getValue(), secondPacket.getValue()
        }) {
            assertEquals(42, packet.getMapId());
            assertEquals(128, packet.getColumns());
            assertEquals(128, packet.getRows());
            assertEquals(0, packet.getX());
            assertEquals(0, packet.getZ());
            assertTrue(packet.isLocked());
            assertFalse(packet.isTrackingPosition());
            assertArrayEquals(pixels, packet.getData());
        }

        AdBoardPacketSender.send(view, new AdBoardFrame.Patch(20, 10, 2, 1, new byte[] {45, 76}), Set.of(first));
        ArgumentCaptor<WrapperPlayServerMapData> patches = ArgumentCaptor.forClass(WrapperPlayServerMapData.class);
        verify(players, org.mockito.Mockito.times(2))
                .sendPacket(org.mockito.ArgumentMatchers.eq(first), patches.capture());
        WrapperPlayServerMapData patch = patches.getAllValues().get(1);
        assertEquals(20, patch.getX());
        assertEquals(10, patch.getZ());
        assertEquals(2, patch.getColumns());
        assertEquals(1, patch.getRows());
        assertArrayEquals(new byte[] {45, 76}, patch.getData());
    }
}

package com.sylvsigns.adboard;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMapData;
import org.bukkit.entity.Player;
import org.bukkit.map.MapView;

import java.util.Set;

final class AdBoardPacketSender {
    private AdBoardPacketSender() {
    }

    static void send(MapView view, byte[] tile, Set<Player> viewers) {
        for (Player player : viewers) {
            WrapperPlayServerMapData packet = new WrapperPlayServerMapData(
                    view.getId(), view.getScale().getValue(), false, view.isLocked(),
                    null, AdBoardRenderer.TILE, AdBoardRenderer.TILE, 0, 0, tile);
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
        }
    }
}

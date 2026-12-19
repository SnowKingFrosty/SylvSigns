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
        send(view, AdBoardFrame.full(tile), viewers);
    }

    static void send(MapView view, AdBoardFrame.Patch patch, Set<Player> viewers) {
        for (Player player : viewers) {
            send(view, patch, player);
        }
    }

    static void send(MapView view, AdBoardFrame.Patch patch, Player player) {
        WrapperPlayServerMapData packet = new WrapperPlayServerMapData(
                view.getId(), view.getScale().getValue(), false, view.isLocked(),
                null, patch.width(), patch.height(), patch.x(), patch.y(), patch.data());
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }
}

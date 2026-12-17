package com.sylvsigns.adboard;

import com.bergerkiller.bukkit.common.events.map.MapClickEvent;
import com.bergerkiller.bukkit.common.events.map.MapKeyEvent;
import com.bergerkiller.bukkit.common.map.MapDisplay;
import com.bergerkiller.bukkit.common.map.MapDisplayProperties;
import com.bergerkiller.bukkit.common.map.MapSessionMode;
import com.bergerkiller.bukkit.common.map.MapTexture;
import com.sylvsigns.SylvSigns;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** BKCommonLib display for the handheld ad board editor. */
public class AdBoardEditorDisplay extends MapDisplay {
    private AdBoardEditorRenderer editor;
    private int displayedVersion = -1;
    private int missingBoardTicks;

    public static ItemStack createItem(SylvSigns plugin, AdBoard board) {
        MapDisplayProperties properties = MapDisplayProperties.createNew(plugin, AdBoardEditorDisplay.class);
        properties.set("board", board.getId());
        properties.setDisplayName("§6AdBoard Editor: " + board.getId());
        ItemStack item = properties.getMapItem();
        plugin.getAdBoardManager().markEditorItem(item);
        return item;
    }

    @Override
    public void onAttached() {
        setSessionMode(MapSessionMode.ONLINE);
        setGlobal(false);
        attachEditor();
    }

    private void attachEditor() {
        SylvSigns plugin = (SylvSigns) getPlugin();
        String id = properties.get("board", String.class);
        AdBoard board = id == null ? null : plugin.getAdBoardManager().getBoard(id);
        if (board == null) {
            return;
        }
        editor = new AdBoardEditorRenderer(plugin, board);
        setReceiveInputWhenHolding(true);
        redraw();
    }

    @Override
    public void onDetached() {
        setReceiveInputWhenHolding(false);
        editor = null;
    }

    @Override
    public void onTick() {
        if (editor == null) {
            attachEditor();
            if (editor == null && ++missingBoardTicks == 100) {
                String message = "Ad board editor references a missing board: " + properties.get("board", String.class);
                getPlugin().getLogger().warning(message);
                for (Player owner : getOwners()) {
                    owner.sendMessage("§c" + message);
                }
            }
        }
        if (editor != null && displayedVersion != editor.getBoard().getVersion()) {
            redraw();
        }
    }

    @Override
    public void onKeyPressed(MapKeyEvent event) {
        if (editor == null) {
            return;
        }
        switch (event.getKey()) {
            case UP -> editor.move(-1);
            case DOWN -> editor.move(1);
            case LEFT -> editor.adjust(-1);
            case RIGHT -> editor.adjust(1);
            case ENTER -> {
                if (closeIfRequested(event.getPlayer(), editor.activate())) {
                    return;
                }
            }
            case BACK -> {
                if (closeIfRequested(event.getPlayer(), editor.back())) {
                    return;
                }
            }
        }
        redraw();
    }

    @Override
    public void onLeftClick(MapClickEvent event) {
        if (editor != null) {
            event.setCancelled(true);
            editor.move(event.getPlayer().isSneaking() ? -1 : 1);
            redraw();
        }
    }

    @Override
    public void onRightClick(MapClickEvent event) {
        if (editor != null) {
            event.setCancelled(true);
            if (!closeIfRequested(event.getPlayer(), editor.activate())) {
                redraw();
            }
        }
    }

    private boolean closeIfRequested(Player player, AdBoardEditorRenderer.Result result) {
        if (result != AdBoardEditorRenderer.Result.CLOSE) {
            return false;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        MapDisplayProperties heldProperties = MapDisplayProperties.of(held);
        if (heldProperties != null && properties.getUniqueId().equals(heldProperties.getUniqueId())) {
            player.getInventory().setItemInMainHand(null);
        } else {
            heldProperties = MapDisplayProperties.of(player.getInventory().getItemInOffHand());
            if (heldProperties != null && properties.getUniqueId().equals(heldProperties.getUniqueId())) {
                player.getInventory().setItemInOffHand(null);
            }
        }
        player.sendMessage("§eClosed ad board editor.");
        return true;
    }

    private void redraw() {
        getLayer().draw(MapTexture.fromImage(editor.renderImage()), 0, 0);
        displayedVersion = editor.getBoard().getVersion();
    }
}

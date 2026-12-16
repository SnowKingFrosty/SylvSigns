package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.adboard.AdBoardEditorRenderer;
import com.sylvsigns.adboard.AdTileRenderer;
import org.bukkit.Material;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.action.Action;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

public class AdBoardListener implements Listener {
    private final SylvSigns plugin;

    public AdBoardListener(SylvSigns plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() == Action.PHYSICAL) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        MapView view = viewOf(item);
        if (view == null) {
            return;
        }

        AdBoardEditorRenderer editor = plugin.getAdBoardManager().getEditorRenderer(view);
        if (editor != null) {
            event.setCancelled(true);
            if (event.getAction().isRightClick()) {
                if (editor.activate() == AdBoardEditorRenderer.Result.CLOSE) {
                    player.getInventory().setItemInMainHand(null);
                    player.sendMessage("§eClosed ad board editor.");
                }
            } else {
                editor.move(player.isSneaking() ? -1 : 1);
            }
            return;
        }

        AdTileRenderer tile = plugin.getAdBoardManager().getTileRenderer(view);
        if (tile != null && event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            plugin.getAdBoardManager().placeTile(tile.getBoard(), view, event.getClickedBlock(), event.getBlockFace());
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                player.getInventory().setItemInMainHand(null);
            }
        }
    }

    @EventHandler
    public void onHangingBreak(HangingBreakEvent event) {
        if (event.getEntity() instanceof ItemFrame frame) {
            plugin.getAdBoardManager().forgetFrame(frame.getUniqueId());
        }
    }

    private MapView viewOf(ItemStack item) {
        if (item == null || item.getType() != Material.FILLED_MAP) {
            return null;
        }
        return item.getItemMeta() instanceof MapMeta meta && meta.hasMapView() ? meta.getMapView() : null;
    }
}

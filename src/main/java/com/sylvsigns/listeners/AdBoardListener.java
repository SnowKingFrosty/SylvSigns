package com.sylvsigns.listeners;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.adboard.AdBoardEditorRenderer;
import com.sylvsigns.adboard.AdTileRenderer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapView;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Routes player input to ad board maps. While the editor map is held, the player is kept in place and
 * W/S move the cursor, A/D adjust values, Space (jump) selects and Shift (sneak) goes back / closes.
 */
public class AdBoardListener implements Listener {
    private static final long KEY_REPEAT_MS = 250;
    public static final String EDITOR_HINT =
            "§eAd board editor: §fW/S§7 move, §fSpace§7 select, §fShift§7 back/close, §fA/D§7 adjust time. "
            + "§7Switch to another item to walk.";

    private final SylvSigns plugin;
    private final Map<UUID, Long> lastKeyPress = new HashMap<>();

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
                handle(player, editor, editor.activate());
            } else {
                editor.move(player.isSneaking() ? -1 : 1);
            }
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            var manager = plugin.getAdBoardManager();
            var placementBoard = manager.getPlacementBoard(item);
            if (placementBoard != null) {
                event.setCancelled(true);
                manager.placeBoard(placementBoard, event.getClickedBlock(), event.getBlockFace());
                consumeOne(player, item);
                player.sendMessage("§a✓ Ad board '" + placementBoard.getId() + "' placed.");
                return;
            }
        }

        AdTileRenderer tile = plugin.getAdBoardManager().getTileRenderer(view);
        if (tile != null && event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            plugin.getAdBoardManager().placeTile(tile.getBoard(), view, event.getClickedBlock(), event.getBlockFace());
            consumeOne(player, item);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        AdBoardEditorRenderer editor = heldEditor(player);
        if (editor == null) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        if (dx == 0 && dy == 0 && dz == 0) {
            return;
        }

        // Hold the player still but let them keep looking around.
        Location hold = from.clone();
        hold.setYaw(to.getYaw());
        hold.setPitch(to.getPitch());
        event.setTo(hold);

        if (player.isFlying()) {
            // Ground jumps are caught by the JUMP statistic; in flight Space just moves the player up.
            if (dy > 0.01 && dx * dx + dz * dz < 1e-4) {
                if (debounce(player)) {
                    handle(player, editor, editor.activate());
                }
                return;
            }
        }
        if (dx * dx + dz * dz < 1e-4 || !debounce(player)) {
            return;
        }

        // Project the attempted movement onto the player's forward and right axes to recover the key pressed.
        double yaw = Math.toRadians(to.getYaw());
        double forward = -Math.sin(yaw) * dx + Math.cos(yaw) * dz;
        double right = -Math.cos(yaw) * dx - Math.sin(yaw) * dz;
        if (Math.abs(forward) >= Math.abs(right)) {
            editor.move(forward > 0 ? -1 : 1);
        } else {
            editor.adjust(right > 0 ? 1 : -1);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onJump(PlayerStatisticIncrementEvent event) {
        if (event.getStatistic() != Statistic.JUMP) {
            return;
        }
        Player player = event.getPlayer();
        AdBoardEditorRenderer editor = heldEditor(player);
        if (editor != null && debounce(player)) {
            handle(player, editor, editor.activate());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }
        Player player = event.getPlayer();
        AdBoardEditorRenderer editor = heldEditor(player);
        if (editor != null) {
            handle(player, editor, editor.back());
        }
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        MapView view = viewOf(player.getInventory().getItem(event.getNewSlot()));
        if (view != null && plugin.getAdBoardManager().getEditorRenderer(view) != null) {
            player.sendMessage(EDITOR_HINT);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastKeyPress.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onHangingBreak(HangingBreakEvent event) {
        if (event.getEntity() instanceof ItemFrame frame) {
            plugin.getAdBoardManager().forgetFrame(frame.getUniqueId());
        }
    }

    private void handle(Player player, AdBoardEditorRenderer editor, AdBoardEditorRenderer.Result result) {
        if (result == AdBoardEditorRenderer.Result.CLOSE) {
            player.getInventory().setItemInMainHand(null);
            lastKeyPress.remove(player.getUniqueId());
            player.sendMessage("§eClosed ad board editor.");
        }
    }

    /** Limits held keys to one action per KEY_REPEAT_MS so a held W scrolls at a readable pace. */
    private boolean debounce(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastKeyPress.get(player.getUniqueId());
        if (last != null && now - last < KEY_REPEAT_MS) {
            return false;
        }
        lastKeyPress.put(player.getUniqueId(), now);
        return true;
    }

    private AdBoardEditorRenderer heldEditor(Player player) {
        MapView view = viewOf(player.getInventory().getItemInMainHand());
        return view == null ? null : plugin.getAdBoardManager().getEditorRenderer(view);
    }

    private void consumeOne(Player player, ItemStack item) {
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }

    private MapView viewOf(ItemStack item) {
        if (item == null || item.getType() != Material.FILLED_MAP) {
            return null;
        }
        return item.getItemMeta() instanceof MapMeta meta && meta.hasMapView() ? meta.getMapView() : null;
    }
}

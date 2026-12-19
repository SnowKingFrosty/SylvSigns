package com.sylvsigns.adboard;

import com.sylvsigns.SylvSigns;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.map.MapView;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdBoardAsyncUpdateTest {
    @TempDir
    Path dataFolder;

    @Test
    void preparesOffThreadAndOnlySynchronizesNewStaticViewers() throws Exception {
        SylvSigns plugin = mock(SylvSigns.class);
        when(plugin.getName()).thenReturn("SylvSigns");
        when(plugin.getDataFolder()).thenReturn(dataFolder.toFile());
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        PluginManager plugins = mock(PluginManager.class);
        when(plugins.isPluginEnabled("packetevents")).thenReturn(true);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        AtomicReference<Runnable> worker = new AtomicReference<>();
        doAnswer(call -> {
            worker.set(call.getArgument(1));
            return null;
        }).when(scheduler).runTaskAsynchronously(eq(plugin), any(Runnable.class));
        World world = mock(World.class);
        Location location = new Location(world, 0, 64, 0);
        Player first = viewer(world, location);
        Player second = viewer(world, location);
        ItemFrame frame = mock(ItemFrame.class);
        when(frame.getLocation()).thenReturn(location);
        when(frame.getTrackedBy()).thenReturn(Set.of());
        MapView view = mock(MapView.class);
        when(view.getId()).thenReturn(42);
        UUID frameId = UUID.randomUUID();

        try (var bukkit = mockStatic(Bukkit.class); var sender = mockStatic(AdBoardPacketSender.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
            bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
            bukkit.when(Bukkit::getWorlds).thenReturn(List.of(world));
            bukkit.when(() -> Bukkit.createMap(world)).thenReturn(view);
            bukkit.when(() -> Bukkit.getEntity(frameId)).thenReturn(frame);
            when(view.getRenderers()).thenReturn(new java.util.ArrayList<>());
            AdBoardManager manager = new AdBoardManager(plugin);
            AdBoard board = manager.createBoard("test", 1, 1);
            board.getFrames().add(frameId);
            var tick = AdBoardManager.class.getDeclaredMethod("tickBoards");
            tick.setAccessible(true);

            tick.invoke(manager);
            tick.invoke(manager);
            verify(scheduler, times(1)).runTaskAsynchronously(eq(plugin), any(Runnable.class));
            sender.verifyNoInteractions();
            CompletableFuture.runAsync(worker.get()).get(5, TimeUnit.SECONDS);
            tick.invoke(manager);
            sender.verifyNoInteractions();
            when(frame.getTrackedBy()).thenReturn(Set.of(first));
            manager.resynchronize(first.getUniqueId());
            tick.invoke(manager);
            sender.verify(() -> AdBoardPacketSender.send(eq(view), any(AdBoardFrame.Patch.class), eq(first)));
            for (int i = 0; i < 15; i++) {
                tick.invoke(manager);
            }
            sender.verifyNoMoreInteractions();

            when(frame.getTrackedBy()).thenReturn(Set.of(first, second));
            manager.resynchronize(second.getUniqueId());
            tick.invoke(manager);
            sender.verify(() -> AdBoardPacketSender.send(eq(view), any(AdBoardFrame.Patch.class), eq(second)));
            sender.verifyNoMoreInteractions();

            manager.resynchronize(first.getUniqueId());
            tick.invoke(manager);
            sender.verify(() -> AdBoardPacketSender.send(eq(view), any(AdBoardFrame.Patch.class), eq(first)), times(2));
            sender.verifyNoMoreInteractions();
            when(frame.getTrackedBy()).thenReturn(Set.of());
            manager.resynchronize(first.getUniqueId());
            manager.resynchronize(second.getUniqueId());
            tick.invoke(manager);
            sender.verifyNoMoreInteractions();

            board.getSlides().add(new AdSlide("latest.png", 9));
            board.touch();
            manager.save(board);
            manager.stop();
            YamlConfiguration saved = YamlConfiguration.loadConfiguration(
                    dataFolder.resolve("adboards").resolve("test.yml").toFile());
            assertEquals("latest.png", saved.getMapList("slides").get(0).get("file"));
            assertEquals(9, saved.getMapList("slides").get(0).get("seconds"));
        }
    }

    private static Player viewer(World world, Location location) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(location);
        return player;
    }
}

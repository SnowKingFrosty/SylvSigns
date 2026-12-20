package com.sylvsigns.commands;

import com.sylvsigns.SylvSigns;
import com.sylvsigns.signs.StationSignManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class SylvBoardCommandTest {
    @Test
    void getUsesTheSavedStationSignPlacementItemInsteadOfHashingTheName() {
        SylvSigns plugin = mock(SylvSigns.class);
        StationSignManager manager = mock(StationSignManager.class);
        when(plugin.getStationSignManager()).thenReturn(manager);
        ItemStack placement = mock(ItemStack.class);
        when(manager.getPlacementItem("Central")).thenReturn(placement);
        Player player = mock(Player.class);
        when(player.hasPermission("sylvsigns.create")).thenReturn(true);
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.addItem(placement)).thenReturn(new HashMap<>());
        try (var bukkit = mockStatic(Bukkit.class)) {
            assertTrue(new SylvBoardCommand(plugin).onCommand(player, mock(Command.class),
                    "sylvboard", new String[] {"get", "Central"}));
            verify(manager).getPlacementItem("Central");
            verify(inventory).addItem(placement);
            bukkit.verifyNoInteractions();
        }
    }

    @Test
    void missingSignReportsAnErrorWithoutGivingAnItem() {
        SylvSigns plugin = mock(SylvSigns.class);
        when(plugin.getStationSignManager()).thenReturn(mock(StationSignManager.class));
        Player player = mock(Player.class);
        when(player.hasPermission("sylvsigns.create")).thenReturn(true);
        new SylvBoardCommand(plugin).onCommand(player, mock(Command.class),
                "sylvboard", new String[] {"get", "missing"});
        verify(player).sendMessage("§cStation sign 'missing' not found!");
        verify(player, never()).getInventory();
    }
}

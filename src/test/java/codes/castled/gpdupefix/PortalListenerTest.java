package codes.castled.gpdupefix;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.EndPortalFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class PortalListenerTest {
    private static final int Y = -12;
    private record Pos(int x, int z) {}
    private final World world = mock(World.class);
    private final Player player = mock(Player.class);
    private final Map<Pos, BlockFace> ring = new HashMap<>();
    private final Set<Pos> empty = new HashSet<>();
    private final Set<Pos> checked = new HashSet<>();
    private final Set<Pos> denied = new HashSet<>();
    private final PortalListener listener = new PortalListener((who, location) -> {
        assertSame(player, who);
        assertSame(world, location.getWorld());
        assertEquals(Y, location.getBlockY());
        Pos pos = new Pos(location.getBlockX(), location.getBlockZ());
        assertTrue(checked.add(pos), "Duplicate permission check at " + pos);
        return denied.contains(pos) ? "No build trust" : null;
    });

    @BeforeEach
    void setup() {
        for (int i = -1; i <= 1; i++) {
            ring.put(new Pos(i, -2), BlockFace.SOUTH);
            ring.put(new Pos(i, 2), BlockFace.NORTH);
            ring.put(new Pos(-2, i), BlockFace.EAST);
            ring.put(new Pos(2, i), BlockFace.WEST);
        }
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(call -> {
            assertEquals(Y, (int) call.getArgument(1));
            return block(new Pos(call.getArgument(0), call.getArgument(2)));
        });
    }

    private Block block(Pos pos) {
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(world);
        when(block.getX()).thenReturn(pos.x);
        when(block.getY()).thenReturn(Y);
        when(block.getZ()).thenReturn(pos.z);
        if (ring.containsKey(pos)) {
            EndPortalFrame data = mock(EndPortalFrame.class);
            when(data.getFacing()).thenReturn(ring.get(pos));
            when(data.hasEye()).thenReturn(!empty.contains(pos));
            when(block.getType()).thenReturn(Material.END_PORTAL_FRAME);
            when(block.getBlockData()).thenReturn(data);
        } else {
            when(block.getType()).thenReturn(Material.AIR);
        }
        return block;
    }

    private PlayerInteractEvent click(Pos pos, Material item, EquipmentSlot hand) {
        PlayerInteractEvent event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK,
                new ItemStack(item), block(pos), BlockFace.UP, hand);
        listener.onInteract(event);
        return event;
    }

    @Test
    void oneProtectedCornerStopsTheLastEyeOnEverySide() {
        denied.add(new Pos(1, 1));
        for (Pos last : ring.keySet()) {
            checked.clear();
            empty.clear();
            empty.add(last);
            PlayerInteractEvent event = click(last, Material.ENDER_EYE, EquipmentSlot.HAND);
            assertEquals(Event.Result.DENY, event.useInteractedBlock(), last.toString());
            assertEquals(Event.Result.DENY, event.useItemInHand());
        }
    }

    @Test
    void offHandCannotCompleteAPartiallyProtectedOpening() {
        Pos last = new Pos(0, 2);
        empty.add(last);
        for (int z = -1; z <= 1; z++) denied.add(new Pos(1, z));
        assertTrue(click(last, Material.ENDER_EYE, EquipmentSlot.OFF_HAND).isCancelled());
        verify(player).sendMessage(org.bukkit.ChatColor.RED + "No build trust");
    }

    @Test
    void allowedOpeningChecksExactlyNineBlocks() {
        Pos last = new Pos(2, -1);
        empty.add(last);
        assertFalse(click(last, Material.ENDER_EYE, EquipmentSlot.HAND).isCancelled());
        Set<Pos> opening = new HashSet<>();
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) opening.add(new Pos(x, z));
        assertEquals(opening, checked);
        verifyNoInteractions(player);
    }

    @Test
    void incompleteOrMisalignedRingsDoNotRequireOpeningTrust() {
        Pos last = new Pos(-2, 1);
        Pos other = new Pos(0, -2);
        empty.add(last);
        empty.add(other);
        denied.add(new Pos(0, 0));
        assertFalse(click(last, Material.ENDER_EYE, EquipmentSlot.HAND).isCancelled());
        empty.remove(other);
        ring.put(other, BlockFace.NORTH);
        assertFalse(click(last, Material.ENDER_EYE, EquipmentSlot.HAND).isCancelled());
        assertTrue(checked.isEmpty());
    }

    @Test
    void unrelatedInteractionsAndAlreadyFilledFramesAreIgnored() {
        Pos frame = new Pos(-2, 0);
        click(frame, Material.ENDER_EYE, EquipmentSlot.HAND);
        empty.add(frame);
        click(frame, Material.STONE, EquipmentSlot.HAND);
        click(new Pos(0, 0), Material.ENDER_EYE, EquipmentSlot.HAND);
        verifyNoInteractions(world);
        assertTrue(checked.isEmpty());
    }
}

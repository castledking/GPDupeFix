package codes.castled.gpdupefix;

import java.util.function.BiFunction;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.EndPortalFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

final class PortalListener implements Listener {
    private static final BlockFace[] INWARD = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.WEST, BlockFace.EAST
    };
    private final BiFunction<Player, Location, String> buildDenial;

    PortalListener(BiFunction<Player, Location, String> buildDenial) {
        this.buildDenial = buildDenial;
    }

    // GP checks the clicked frame at LOW. Stop the final eye before vanilla changes the opening.
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getMaterial() != Material.ENDER_EYE) return;
        Block frame = event.getClickedBlock();
        if (frame == null || frame.getType() != Material.END_PORTAL_FRAME) return;
        BlockData data = frame.getBlockData();
        if (!(data instanceof EndPortalFrame) || ((EndPortalFrame) data).hasEye()) return;

        BlockFace inward = ((EndPortalFrame) data).getFacing();
        int dx = inward.getModX();
        int dz = inward.getModZ();
        World world = frame.getWorld();
        int y = frame.getY();
        // The clicked frame can occupy any of the three positions on its side.
        for (int offset = -1; offset <= 1; offset++) {
            int cx = frame.getX() + 2 * dx + offset * dz;
            int cz = frame.getZ() + 2 * dz - offset * dx;
            if (!completesRing(frame, cx, cz)) continue;

            for (int x = cx - 1; x <= cx + 1; x++) {
                for (int z = cz - 1; z <= cz + 1; z++) {
                    String reason = buildDenial.apply(event.getPlayer(), new Location(world, x, y, z));
                    if (reason == null) continue;
                    event.setCancelled(true);
                    event.getPlayer().sendMessage(ChatColor.RED + reason);
                    return;
                }
            }
        }
    }

    private static boolean completesRing(Block clicked, int cx, int cz) {
        for (BlockFace face : INWARD) {
            int dx = face.getModX();
            int dz = face.getModZ();
            for (int offset = -1; offset <= 1; offset++) {
                int x = cx - 2 * dx + offset * dz;
                int z = cz - 2 * dz - offset * dx;
                if (x == clicked.getX() && z == clicked.getZ()) continue;
                Block block = clicked.getWorld().getBlockAt(x, clicked.getY(), z);
                if (block.getType() != Material.END_PORTAL_FRAME) return false;
                BlockData data = block.getBlockData();
                if (!(data instanceof EndPortalFrame)) return false;
                EndPortalFrame frame = (EndPortalFrame) data;
                if (!frame.hasEye() || frame.getFacing() != face) return false;
            }
        }
        return true;
    }
}

package codes.castled.gpdupefix;

import me.ryanhamshire.GriefPrevention.GriefPrevention;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

public final class GPDupeFix extends JavaPlugin {
    @Override
    public void onEnable() {
        GriefPrevention gp = JavaPlugin.getPlugin(GriefPrevention.class);
        PortalListener listener = new PortalListener((player, location) ->
                gp.allowBuild(player, location, Material.END_PORTAL_FRAME));
        getServer().getPluginManager().registerEvents(listener, this);
    }
}

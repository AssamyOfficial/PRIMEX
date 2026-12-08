package corp.prime.primex;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.*;

public final class JesusListener implements Listener {
    private static final Set<UUID> ACTIVE = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Float> ORIGINAL = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Location> FAKE_BLOCKS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_BOOST = new java.util.concurrent.ConcurrentHashMap<>();
    private final PrimeX plugin;
    public JesusListener(PrimeX plugin) { this.plugin = plugin; }

    public static void toggle(Player p, PrimeX plugin) {
        UUID id = p.getUniqueId();
        if (ACTIVE.remove(id)) {
            restore(p);
            p.sendMessage(MiniMessage.miniMessage().deserialize(plugin.getConfig().getString("settings.prefix","") + " " + plugin.getConfig().getString("messages.jesus-disabled","")));
        } else {
            ACTIVE.add(id); ORIGINAL.put(id, p.getWalkSpeed());
            p.setWalkSpeed((float)plugin.getConfig().getDouble("settings.jesus.starting-walk-speed",0.20));
            p.sendMessage(MiniMessage.miniMessage().deserialize(plugin.getConfig().getString("settings.prefix","") + " " + plugin.getConfig().getString("messages.jesus-enabled","")));
        }
    }

    @EventHandler public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null) return;
        if (e.getFrom().getBlockX()==e.getTo().getBlockX() && e.getFrom().getBlockY()==e.getTo().getBlockY()
                && e.getFrom().getBlockZ()==e.getTo().getBlockZ()) return;
        Player p=e.getPlayer(); UUID id=p.getUniqueId();
        if (!ACTIVE.contains(id)) return;
        Location under=p.getLocation().clone().subtract(0,1,0).getBlock().getLocation();
        Material type=under.getBlock().getType();
        if (type==Material.WATER) {
            Location previous=FAKE_BLOCKS.get(id);
            if (previous!=null && !previous.equals(under)) restoreBlock(p,previous);
            p.sendBlockChange(under,Material.FROSTED_ICE.createBlockData());
            FAKE_BLOCKS.put(id,under);
            long now=System.currentTimeMillis(), last=LAST_BOOST.getOrDefault(id,now);
            if (now-last>=1000L) {
                float max=(float)plugin.getConfig().getDouble("settings.jesus.maximum-walk-speed",0.60);
                float add=(float)plugin.getConfig().getDouble("settings.jesus.acceleration-per-second",0.025);
                p.setWalkSpeed(Math.min(max,p.getWalkSpeed()+add)); LAST_BOOST.put(id,now);
            }
        } else {
            restoreBlock(p,FAKE_BLOCKS.remove(id));
            p.setWalkSpeed((float)plugin.getConfig().getDouble("settings.jesus.starting-walk-speed",0.20));
            LAST_BOOST.remove(id);
        }
    }
    @EventHandler public void onQuit(PlayerQuitEvent e) {
        Player p=e.getPlayer(); UUID id=p.getUniqueId();
        ACTIVE.remove(id); FAKE_BLOCKS.remove(id); LAST_BOOST.remove(id); ORIGINAL.remove(id);
    }
    private static void restore(Player p) {
        UUID id=p.getUniqueId(); restoreBlock(p,FAKE_BLOCKS.remove(id));
        Float speed=ORIGINAL.remove(id); if(speed!=null) p.setWalkSpeed(speed);
        LAST_BOOST.remove(id);
    }
    private static void restoreBlock(Player p,Location loc) {
        if(loc!=null && loc.getWorld()!=null) p.sendBlockChange(loc,loc.getBlock().getBlockData());
    }
}
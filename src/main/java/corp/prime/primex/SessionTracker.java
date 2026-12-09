package corp.prime.primex;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionTracker implements Listener {
    private final Map<UUID, Long> startedAt = new ConcurrentHashMap<>();

    public void start(Player player) {
        startedAt.putIfAbsent(player.getUniqueId(), System.nanoTime());
    }

    public Duration elapsed(Player player) {
        Long start = startedAt.get(player.getUniqueId());
        if (start == null) {
            start(player);
            start = startedAt.get(player.getUniqueId());
        }
        return Duration.ofNanos(Math.max(0L, System.nanoTime() - start));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        start(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        startedAt.remove(event.getPlayer().getUniqueId());
    }
}

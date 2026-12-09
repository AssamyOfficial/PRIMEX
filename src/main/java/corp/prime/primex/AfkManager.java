package corp.prime.primex;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AfkManager implements Listener {
    private final PrimeX plugin;
    private final Set<UUID> afk = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<UUID, Long> combatUntil = new ConcurrentHashMap<>();

    public AfkManager(PrimeX plugin) {
        this.plugin = plugin;
    }

    public boolean toggle(Player player) {
        if (afk.remove(player.getUniqueId())) return false;
        afk.add(player.getUniqueId());
        return true;
    }

    public boolean isAfk(Player player) {
        return afk.contains(player.getUniqueId());
    }

    public long getCombatSecondsLeft(Player player) {
        Long until = combatUntil.get(player.getUniqueId());
        if (until == null || until <= System.currentTimeMillis()) {
            if (until != null) combatUntil.remove(player.getUniqueId(), until);
            return 0L;
        }
        return Math.max(1L, (until - System.currentTimeMillis() + 999L) / 1000L);
    }

    private boolean godModeEnabled() {
        return plugin.getConfig().getBoolean("settings.afk.god-mode.enabled", false);
    }

    private void tagCombat(Player player) {
        long seconds = Math.max(0L, plugin.getConfig().getLong("settings.afk.combat-tag-seconds", 10L));
        if (seconds > 0L) combatUntil.put(player.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }

    private Player getPlayerDamager(Entity damager) {
        if (damager instanceof Player player) return player;
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) return player;
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAfkDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && isAfk(player) && godModeEnabled()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombatDamage(EntityDamageByEntityEvent event) {
        Player attacker = getPlayerDamager(event.getDamager());
        if (attacker == null || !(event.getEntity() instanceof Player victim)) return;
        tagCombat(attacker);
        tagCombat(victim);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() != null && !event.getFrom().toVector().equals(event.getTo().toVector())) {
            becomeActive(event.getPlayer());
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        becomeActive(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        afk.remove(event.getPlayer().getUniqueId());
        combatUntil.remove(event.getPlayer().getUniqueId());
    }

    private void becomeActive(Player player) {
        if (!afk.remove(player.getUniqueId())) return;
        plugin.scheduler().run(player, () -> send(player, "afk-disabled"));
    }

    public void sendConsole(org.bukkit.command.CommandSender sender) {
        sender.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage()
                .deserialize(plugin.getConfig().getString("messages.players-only", "<red>Эту команду может выполнить только игрок.")));
    }

    public void send(Player player, String key) {
        send(player, key, -1L);
    }

    public void send(Player player, String key, long seconds) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, "<gray>Сообщение не найдено.");
        if (seconds >= 0L) message = message.replace("%seconds%", String.valueOf(seconds));
        player.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(prefix + " " + message));
    }
}

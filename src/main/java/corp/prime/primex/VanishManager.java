package corp.prime.primex;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VanishManager implements Listener {
    private final PrimeX plugin;
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();
    private final java.util.Map<UUID, PermissionAttachment> discordAttachments = new ConcurrentHashMap<>();

    public VanishManager(PrimeX plugin) {
        this.plugin = plugin;
    }

    public boolean isVanished(Player player) {
        return vanished.contains(player.getUniqueId());
    }

    public void toggle(Player player) {
        setVanished(player, !isVanished(player));
    }

    public void setVanished(Player player, boolean value) {
        if (value && !plugin.getConfig().getBoolean("settings.vanish.enabled", true)) {
            player.sendMessage(plugin.miniMessage().deserialize(prefix() + " <red>Vanish отключён на сервере."));
            return;
        }
        if (value) vanished.add(player.getUniqueId());
        else vanished.remove(player.getUniqueId());

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(player.getUniqueId())) continue;
            plugin.scheduler().run(viewer, () -> {
                if (!viewer.isOnline()) return;
                if (value && !viewer.hasPermission(seePermission())) {
                    viewer.hidePlayer(plugin, player);
                } else {
                    viewer.showPlayer(plugin, player);
                }
            });
        }

        syncIntegrations(player, value);
        String key = value ? "vanish-enabled" : "vanish-disabled";
        player.sendMessage(plugin.miniMessage().deserialize(prefix() + " " +
                plugin.getConfig().getString("messages." + key,
                        value ? "<green>Вы стали невидимы." : "<yellow>Вы снова видимы.")));
    }

    private String seePermission() {
        return plugin.getConfig().getString("settings.vanish.see-permission", "primex.vanish.see");
    }

    private void syncIntegrations(Player player, boolean value) {
        syncEssentials(player, value);
        syncDynmap(player, value);
        syncSquaremap(player, value);
        syncDiscordSrv(player, value);
    }

    private void syncDiscordSrv(Player player, boolean value) {
        if (!Bukkit.getPluginManager().isPluginEnabled("DiscordSRV")) return;
        if (value && !plugin.getConfig().getBoolean("settings.vanish.discordsrv-sync", true)) return;
        PermissionAttachment old = discordAttachments.remove(player.getUniqueId());
        if (old != null) old.remove();
        if (!value) return;
        PermissionAttachment attachment = player.addAttachment(plugin);
        attachment.setPermission("discordsrv.silentjoin", true);
        attachment.setPermission("discordsrv.silentquit", true);
        discordAttachments.put(player.getUniqueId(), attachment);
    }

    private void syncDynmap(Player player, boolean value) {
        if (!Bukkit.getPluginManager().isPluginEnabled("dynmap")) return;
        if (value && !plugin.getConfig().getBoolean("settings.vanish.dynmap-sync", true)) return;
        try {
            Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");
            Method assertion = dynmap.getClass().getMethod("assertPlayerInvisibility", Player.class, boolean.class, Plugin.class);
            assertion.invoke(dynmap, player, value, plugin);
        } catch (NoSuchMethodException ignored) {
            try {
                Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");
                Method visibility = dynmap.getClass().getMethod("setPlayerVisiblity", Player.class, boolean.class);
                visibility.invoke(dynmap, player, !value);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                plugin.getLogger().fine("Dynmap visibility integration unavailable: " + exception.getMessage());
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().fine("Dynmap visibility integration unavailable: " + exception.getMessage());
        }
    }

    private void syncSquaremap(Player player, boolean value) {
        if (!Bukkit.getPluginManager().isPluginEnabled("squaremap")) return;
        if (value && !plugin.getConfig().getBoolean("settings.vanish.squaremap-sync", true)) return;
        try {
            Class<?> apiClass = Class.forName("xyz.jpenilla.squaremap.api.Squaremap");
            var registration = Bukkit.getServicesManager().getRegistration(apiClass);
            Object squaremap = registration == null ? null : registration.getProvider();
            if (squaremap == null) {
                Method load = Bukkit.getServicesManager().getClass().getMethod("load", Class.class);
                squaremap = load.invoke(Bukkit.getServicesManager(), apiClass);
            }
            if (squaremap == null) return;
            Object playerManager = squaremap.getClass().getMethod("playerManager").invoke(squaremap);
            Method visibility = playerManager.getClass().getMethod(value ? "hide" : "show", UUID.class);
            visibility.invoke(playerManager, player.getUniqueId());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().fine("squaremap visibility integration unavailable: " + exception.getMessage());
        }
    }

    private void syncEssentials(Player player, boolean value) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Essentials")) return;
        if (value && !plugin.getConfig().getBoolean("settings.vanish.essentialsx-sync", true)) return;
        try {
            Object essentials = Bukkit.getPluginManager().getPlugin("Essentials");
            Method getUser = essentials.getClass().getMethod("getUser", UUID.class);
            Object user = getUser.invoke(essentials, player.getUniqueId());
            Method setVanished = user.getClass().getMethod("setVanished", boolean.class);
            setVanished.invoke(user, value);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().fine("EssentialsX vanish sync is unavailable: " + exception.getMessage());
        }
    }

    private void hideExistingVanished(Player viewer) {
        if (viewer.hasPermission(seePermission())) return;
        for (Player hidden : Bukkit.getOnlinePlayers()) {
            if (isVanished(hidden) && !hidden.getUniqueId().equals(viewer.getUniqueId())) {
                viewer.hidePlayer(plugin, hidden);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();
        plugin.scheduler().run(joining, () -> hideExistingVanished(joining));
        if (isVanished(joining) && plugin.getConfig().getBoolean("settings.vanish.suppress-join-quit", true)) {
            event.joinMessage(null);
        }
        if (isVanished(joining)) {
            syncIntegrations(joining, true);
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(joining.getUniqueId()) && !viewer.hasPermission(seePermission())) {
                    plugin.scheduler().run(viewer, () -> viewer.hidePlayer(plugin, joining));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        if (isVanished(event.getPlayer()) && plugin.getConfig().getBoolean("settings.vanish.suppress-join-quit", true)) {
            event.quitMessage(null);
        }
        vanished.remove(event.getPlayer().getUniqueId());
        syncIntegrations(event.getPlayer(), false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && isVanished(player)
                && plugin.getConfig().getBoolean("settings.vanish.disable-pickup", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobTarget(EntityTargetLivingEntityEvent event) {
        Entity target = event.getTarget();
        if (target instanceof Player player && isVanished(player)
                && plugin.getConfig().getBoolean("settings.vanish.ignore-mob-target", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (isVanished(player) && plugin.getConfig().getBoolean("settings.vanish.block-chat", true)) {
            event.setCancelled(true);
            plugin.scheduler().run(player, () -> player.sendMessage(plugin.miniMessage().deserialize(
                    prefix() + " " + plugin.getConfig().getString("messages.vanish-chat-blocked",
                            "<yellow>Сообщение не отправлено: вы находитесь в режиме невидимости."))));
        }
    }

    public void disable() {
        for (Player hidden : Bukkit.getOnlinePlayers()) {
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(hidden.getUniqueId())) {
                    plugin.scheduler().run(viewer, () -> viewer.showPlayer(plugin, hidden));
                }
            }
            if (isVanished(hidden)) syncIntegrations(hidden, false);
        }
        for (PermissionAttachment attachment : discordAttachments.values()) attachment.remove();
        discordAttachments.clear();
        vanished.clear();
    }

    private String prefix() {
        return plugin.getConfig().getString("settings.prefix", "");
    }
}

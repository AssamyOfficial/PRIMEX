package corp.prime.primex;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;\nimport org.bukkit.plugin.Plugin;\nimport org.bukkit.permissions.PermissionAttachment;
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
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();\n    private final java.util.Map<UUID, PermissionAttachment> discordAttachments = new ConcurrentHashMap<>();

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
        if (!plugin.getConfig().getBoolean("settings.vanish.enabled", true)) {
            player.sendMessage(plugin.miniMessage().deserialize(prefix() + " <red>Vanish отключён на сервере."));
            return;
        }
        if (value) vanished.add(player.getUniqueId());
        else vanished.remove(player.getUniqueId());

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(player.getUniqueId())) continue;
            plugin.scheduler().run(viewer, () -> {
                if (!viewer.isOnline()) return;
                if (value && !viewer.hasPermission("primex.vanish.see")) {
                    viewer.hidePlayer(plugin, player);
                } else {
                    viewer.showPlayer(plugin, player);
                }
            });
        }

        if (plugin.getConfig().getBoolean("settings.vanish.essentialsx-sync", true)) {
            syncEssentials(player, value);
        }
        String key = value ? "vanish-enabled" : "vanish-disabled";
        player.sendMessage(plugin.miniMessage().deserialize(prefix() + " " +
                plugin.getConfig().getString("messages." + key,
                        value ? "<green>Вы стали невидимы." : "<yellow>Вы снова видимы.")));
    }

    private void syncIntegrations(Player player, boolean value) {\n        syncEssentials(player, value);\n        syncDynmap(player, value);\n        syncDiscordSrv(player, value);\n    }\n\n    private void syncDiscordSrv(Player player, boolean value) {\n        if (!Bukkit.getPluginManager().isPluginEnabled("DiscordSRV")) return;\n        PermissionAttachment old = discordAttachments.remove(player.getUniqueId());\n        if (old != null) old.remove();\n        if (!value) return;\n        PermissionAttachment attachment = player.addAttachment(plugin);\n        attachment.setPermission("discordsrv.silentjoin", true);\n        attachment.setPermission("discordsrv.silentquit", true);\n        discordAttachments.put(player.getUniqueId(), attachment);\n    }\n\n    private void syncDynmap(Player player, boolean value) {\n        if (!Bukkit.getPluginManager().isPluginEnabled("dynmap")) return;\n        try {\n            Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");\n            Method assertion = dynmap.getClass().getMethod("assertPlayerInvisibility", Player.class, boolean.class, Plugin.class);\n            assertion.invoke(dynmap, player, value, plugin);\n        } catch (NoSuchMethodException ignored) {\n            try {\n                Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");\n                Method visibility = dynmap.getClass().getMethod("setPlayerVisiblity", Player.class, boolean.class);\n                visibility.invoke(dynmap, player, !value);\n            } catch (ReflectiveOperationException | RuntimeException exception) {\n                plugin.getLogger().fine("Dynmap visibility integration unavailable: " + exception.getMessage());\n            }\n        } catch (ReflectiveOperationException | RuntimeException exception) {\n            plugin.getLogger().fine("Dynmap visibility integration unavailable: " + exception.getMessage());\n        }\n    }\n\n    private void syncEssentials(Player player, boolean value) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Essentials")) return;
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
        if (viewer.hasPermission("primex.vanish.see")) return;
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
            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.getUniqueId().equals(joining.getUniqueId()) && !viewer.hasPermission("primex.vanish.see")) {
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
        syncEssentials(event.getPlayer(), false);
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
        for (PermissionAttachment attachment : discordAttachments.values()) attachment.remove();\n        discordAttachments.clear();\n        vanished.clear();
    }

    private String prefix() {
        return plugin.getConfig().getString("settings.prefix", "");
    }
}

package corp.prime.primex;

import net.kyori.adventure.text.minimessage.MiniMessage;
import java.lang.management.ManagementFactory;
import java.time.Duration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public final class PrimeXCommand implements CommandExecutor, TabCompleter {
    private final PrimeX plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();

    public PrimeXCommand(PrimeX plugin) {
        this.plugin = plugin;
    }

    private void send(CommandSender sender, String key) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String body = plugin.getConfig().getString("messages." + key, "<red>Сообщение не найдено.");
        sender.sendMessage(mini.deserialize(prefix + " " + body));
    }

    private void send(CommandSender sender, String key, String target) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String body = plugin.getConfig().getString("messages." + key, "<red>Сообщение не найдено.")
                .replace("%player%", target).replace("%mode%", target);
        sender.sendMessage(mini.deserialize(prefix + " " + body));
    }

    private void sendGameModeOther(CommandSender sender, String player, String mode) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String body = plugin.getConfig().getString("messages.gamemode-other", "<green>%player%: %mode%")
                .replace("%player%", player).replace("%mode%", mode);
        sender.sendMessage(mini.deserialize(prefix + " " + body));
    }

    private void reply(CommandSender sender, Runnable action) {
        if (sender instanceof Player player) plugin.scheduler().run(player, action);
        else action.run();
    }

    private boolean permit(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        send(sender, "no-permission");
        return false;
    }

    private boolean playerOnly(CommandSender sender) {
        if (sender instanceof Player) return true;
        send(sender, "players-only");
        return false;
    }

    private Player find(CommandSender sender, String name) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) send(sender, "player-not-found");
        return player;
    }

    private void heal(Player player) {
        if (player.isDead()) return;
        double max = Objects.requireNonNull(player.getAttribute(Attribute.GENERIC_MAX_HEALTH)).getValue();
        player.setHealth(max);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setFallDistance(0f);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);

        if (name.equals("primex")) {
            if (!permit(sender, "primex.admin")) return true;
            if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
                for (String line : plugin.getConfig().getStringList("messages.help")) {
                    sender.sendMessage(mini.deserialize(line));
                }
            } else if (args[0].equalsIgnoreCase("version")) {
                String title = plugin.getConfig().getString("branding.title", "<#75DFFF><bold>PRIMEX</bold></#75DFFF>");
                sender.sendMessage(mini.deserialize(title + " <dark_gray>•</dark_gray> <gray>v" + plugin.getDescription().getVersion()));
                sender.sendMessage(mini.deserialize("<gray>Разработчик: <white>PrimeDev</white>"));
                sender.sendMessage(mini.deserialize("<gray>VK: <click:open_url:'https://vk.ru/pro100_3abei'><aqua>vk.ru/pro100_3abei</aqua></click>"));
                sender.sendMessage(mini.deserialize("<gray>Telegram: <click:open_url:'https://t.me/pro100_3abei'><aqua>t.me/pro100_3abei</aqua></click>"));
                sender.sendMessage(mini.deserialize("<gray>Discord: <click:open_url:'https://discord.gg/hy5MCU4pa'><aqua>PrimeDev server</aqua></click> <dark_gray>•</dark_gray> <gray>assamy_"));
            } else {
                send(sender, "px-usage");
            }
            return true;
        }

        if (Set.of("gm", "gmc", "gms", "gma", "gmsp").contains(name)) {
            handleGameMode(sender, name, args);
            return true;
        }

        switch (name) {
            case "fly" -> handleFly(sender, args);
            case "time" -> handleTime(sender);
            case "uptime" -> handleUptime(sender, args);
            case "vanish" -> {
                if (!permit(sender, "primex.vanish") || !playerOnly(sender)) return true;
                plugin.vanishManager().toggle((Player) sender);
            }
            case "godmode" -> {
                if (args.length == 0) {
                    if (!permit(sender, "primex.godmode") || !playerOnly(sender)) return true;
                    Player player = (Player) sender;
                    player.setInvulnerable(!player.isInvulnerable());
                    send(sender, player.isInvulnerable() ? "godmode-enabled" : "godmode-disabled");
                } else {
                    if (!permit(sender, "primex.godmode.others")) return true;
                    Player player = find(sender, args[0]);
                    if (player == null) return true;
                    plugin.scheduler().run(player, () -> {
                        boolean enabled = !player.isInvulnerable();
                        player.setInvulnerable(enabled);
                        reply(sender, () -> send(sender, enabled ? "godmode-other-enabled" : "godmode-other-disabled", player.getName()));
                    });
                }
            }
            case "heal" -> {
                if (args.length == 0) {
                    if (!permit(sender, "primex.heal") || !playerOnly(sender)) return true;
                    heal((Player) sender);
                    send(sender, "healed");
                } else {
                    if (!permit(sender, "primex.heal.others")) return true;
                    Player player = find(sender, args[0]);
                    if (player != null) plugin.scheduler().run(player, () -> {
                        heal(player);
                        reply(sender, () -> send(sender, "healed-other", player.getName()));
                    });
                }
            }
            case "kill" -> {
                if (!permit(sender, "primex.kill")) return true;
                if (args.length == 0) {
                    send(sender, "usage-kill");
                    return true;
                }
                Player player = find(sender, args[0]);
                if (player != null) plugin.scheduler().run(player, () -> {
                    player.setHealth(0.0);
                    reply(sender, () -> send(sender, "killed", player.getName()));
                });
            }
            case "revive" -> {
                if (!permit(sender, "primex.revive")) return true;
                if (args.length == 0) {
                    send(sender, "usage-revive");
                    return true;
                }
                Player player = find(sender, args[0]);
                if (player != null) plugin.scheduler().run(player, () -> {
                    if (!player.isDead()) {
                        reply(sender, () -> send(sender, "not-dead", player.getName()));
                        return;
                    }
                    player.spigot().respawn();
                    plugin.scheduler().runLater(player, () -> {
                        if (player.isOnline() && !player.isDead()) {
                            heal(player);
                            reply(sender, () -> send(sender, "revived", player.getName()));
                        }
                    }, 2L);
                });
            }
            case "die" -> {
                if (!permit(sender, "primex.die") || !playerOnly(sender)) return true;
                Player player = (Player) sender;
                player.setHealth(0.0);
                send(sender, "died");
            }
            case "maim" -> {
                if (!permit(sender, "primex.maim")) return true;
                if (args.length == 0) {
                    send(sender, "usage-maim");
                    return true;
                }
                Player player = find(sender, args[0]);
                if (player != null) plugin.scheduler().run(player, () -> {
                    reply(sender, () -> send(sender, "maim-start", player.getName()));
                    player.sendMessage(mini.deserialize(plugin.getConfig().getString("settings.prefix", "") + " " + plugin.getConfig().getString("messages.maim-victim", "")));
                    maim(player);
                });
            }
            case "jesus" -> {
                if (!permit(sender, "primex.jesus") || !playerOnly(sender)) return true;
                JesusListener.toggle((Player) sender, plugin);
            }
            default -> {
                return false;
            }
        }
        return true;
    }


    private void handleTime(CommandSender sender) {
        if (!permit(sender, "primex.time") || !playerOnly(sender)) return;
        Duration duration = plugin.sessionTracker().elapsed((Player) sender);
        String body = plugin.getConfig().getString("messages.time",
                "<gray>Текущая сессия: <white>%time%</white>.");
        sender.sendMessage(mini.deserialize(plugin.getConfig().getString("settings.prefix", "") + " "
                + body.replace("%time%", formatDuration(duration))));
    }

    private void handleUptime(CommandSender sender, String[] args) {
        if (!permit(sender, "primex.uptime")) return;
        long uptimeMillis = ManagementFactory.getRuntimeMXBean().getUptime();
        String formatted = formatDuration(Duration.ofMillis(uptimeMillis));
        if (args.length > 0 && args[0].equalsIgnoreCase("more")) {
            if (!permit(sender, "primex.uptime.more")) return;
            Runtime runtime = Runtime.getRuntime();
            long used = runtime.totalMemory() - runtime.freeMemory();
            List<String> lines = plugin.getConfig().getStringList("messages.uptime-more");
            if (lines.isEmpty()) {
                lines = List.of(
                        "<#75DFFF><bold>ИНФОРМАЦИЯ О СЕРВЕРЕ</bold>",
                        "<gray>Аптайм: <white>%uptime%</white>",
                        "<gray>Ядро: <white>%server%</white>",
                        "<gray>Версия Minecraft: <white>%minecraft%</white>",
                        "<gray>Игроки: <white>%online%/%max%</white>",
                        "<gray>Миры: <white>%worlds%</white>",
                        "<gray>Java: <white>%java%</white>",
                        "<gray>Память: <white>%used% / %max-memory% MB</white>"
                );
            }
            for (String line : lines) {
                sender.sendMessage(mini.deserialize(plugin.getConfig().getString("settings.prefix", "") + " "
                        + line.replace("%uptime%", formatted)
                        .replace("%server%", Bukkit.getName())
                        .replace("%minecraft%", Bukkit.getMinecraftVersion())
                        .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                        .replace("%max%", String.valueOf(Bukkit.getMaxPlayers()))
                        .replace("%worlds%", String.valueOf(Bukkit.getWorlds().size()))
                        .replace("%java%", System.getProperty("java.version"))
                        .replace("%used%", String.valueOf(used / 1024 / 1024))
                        .replace("%max-memory%", String.valueOf(runtime.maxMemory() / 1024 / 1024))));
            }
            return;
        }
        String body = plugin.getConfig().getString("messages.uptime",
                "<gray>Сервер работает: <white>%uptime%</white>.");
        sender.sendMessage(mini.deserialize(plugin.getConfig().getString("settings.prefix", "") + " "
                + body.replace("%uptime%", formatted)));
    }

    private String formatDuration(Duration duration) {
        long seconds = Math.max(0L, duration.getSeconds());
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long remaining = seconds % 60;
        if (days > 0) return days + " д. " + hours + " ч. " + minutes + " мин.";
        if (hours > 0) return hours + " ч. " + minutes + " мин. " + remaining + " сек.";
        if (minutes > 0) return minutes + " мин. " + remaining + " сек.";
        return remaining + " сек.";
    }

    private void handleGameMode(CommandSender sender, String command, String[] args) {
        GameMode mode;
        int targetIndex;
        if (command.equals("gm")) {
            if (args.length == 0) {
                send(sender, "usage-gm");
                return;
            }
            mode = parseGameMode(args[0]);
            if (mode == null) {
                send(sender, "invalid-gamemode");
                return;
            }
            targetIndex = 1;
        } else {
            mode = switch (command) {
                case "gmc" -> GameMode.CREATIVE;
                case "gms" -> GameMode.SURVIVAL;
                case "gma" -> GameMode.ADVENTURE;
                case "gmsp" -> GameMode.SPECTATOR;
                default -> throw new IllegalStateException("Unexpected command: " + command);
            };
            targetIndex = 0;
        }

        if (args.length > targetIndex) {
            if (!permit(sender, "primex.gamemode.others")) return;
            Player target = find(sender, args[targetIndex]);
            if (target == null) return;
            GameMode selected = mode;
            plugin.scheduler().run(target, () -> {
                target.setGameMode(selected);
                reply(sender, () -> sendGameModeOther(sender, target.getName(), gameModeName(selected)));
            });
            return;
        }

        if (!permit(sender, "primex.gamemode") || !playerOnly(sender)) return;
        Player player = (Player) sender;
        player.setGameMode(mode);
        send(sender, "gamemode-self", gameModeName(mode));
    }

    private GameMode parseGameMode(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "0", "s", "survival" -> GameMode.SURVIVAL;
            case "1", "c", "creative" -> GameMode.CREATIVE;
            case "2", "a", "adventure" -> GameMode.ADVENTURE;
            case "3", "sp", "spectator" -> GameMode.SPECTATOR;
            default -> null;
        };
    }

    private String gameModeName(GameMode mode) {
        return switch (mode) {
            case SURVIVAL -> "Выживание";
            case CREATIVE -> "Творческий";
            case ADVENTURE -> "Приключение";
            case SPECTATOR -> "Наблюдатель";
        };
    }

    private void handleFly(CommandSender sender, String[] args) {
        if (args.length > 0) {
            if (!permit(sender, "primex.fly.others")) return;
            Player target = find(sender, args[0]);
            if (target == null) return;
            plugin.scheduler().run(target, () -> {
                boolean enabled = !target.getAllowFlight();
                target.setAllowFlight(enabled);
                if (!enabled && target.isFlying()) target.setFlying(false);
                reply(sender, () -> send(sender, enabled ? "fly-other-enabled" : "fly-other-disabled", target.getName()));
            });
            return;
        }

        if (!permit(sender, "primex.fly") || !playerOnly(sender)) return;
        Player player = (Player) sender;
        boolean enabled = !player.getAllowFlight();
        player.setAllowFlight(enabled);
        if (!enabled && player.isFlying()) player.setFlying(false);
        send(sender, enabled ? "fly-enabled" : "fly-disabled");
    }

    private void maim(Player player) {
        double stop = plugin.getConfig().getDouble("settings.maim.stop-health", 4.0);
        double damage = plugin.getConfig().getDouble("settings.maim.damage-per-hit", 2.0);
        long delay = Math.max(1L, plugin.getConfig().getLong("settings.maim.hit-interval-ticks", 10L));
        plugin.scheduler().runLater(player, () -> {
            if (!player.isOnline() || player.isDead() || player.getHealth() <= stop) return;
            player.damage(Math.min(damage, Math.max(0.0, player.getHealth() - stop)));
            if (!player.isDead() && player.getHealth() > stop) maim(player);
        }, delay);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("primex") && args.length == 1) return List.of("help", "version");
        if (name.equals("uptime") && args.length == 1) return List.of("more").stream().filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (name.equals("gm") && args.length == 1) return List.of("0", "1", "2", "3", "survival", "creative", "adventure", "spectator")
                .stream().filter(value -> value.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (Set.of("gm", "gmc", "gms", "gma", "gmsp", "fly", "godmode", "heal", "kill", "revive", "maim").contains(name)) {
            int playerArg = name.equals("gm") ? 1 : (Set.of("gmc", "gms", "gma", "gmsp").contains(name) ? 0 : 0);
            if (args.length == playerArg + 1 && (!name.equals("gm") || args.length > 1)) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(args[args.length - 1].toLowerCase(Locale.ROOT))).toList();
            }
        }
        return Collections.emptyList();
    }
}

package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class NavigationCommand implements CommandExecutor, TabCompleter {
    private final PrimeX plugin;

    public NavigationCommand(PrimeX plugin) {
        this.plugin = plugin;
    }

    private void message(CommandSender sender, String body) {
        sender.sendMessage(plugin.miniMessage().deserialize(
                plugin.getConfig().getString("settings.prefix", "<#75DFFF><bold>PRIMEX</bold></#75DFFF> <dark_gray>»</dark_gray>")
                        + " " + body));
    }

    private void homeMessage(CommandSender sender, String key, String name) {
        String body = switch (key) {
            case "set" -> "<green>⌂ Дом <white>" + name + "</white> сохранён.";
            case "delete" -> "<green>⌂ Дом <white>" + name + "</white> удалён.";
            case "teleport" -> "<green>⌖ Телепортация домой выполнена.";
            case "empty" -> "<yellow>У вас пока нет сохранённых домов. Используйте <white>/sethome</white>.";
            case "list" -> "<aqua>⌂ Ваши дома: <white>" + name + "</white>";
            case "invalid" -> "<red>Некорректное имя. Используйте 1–16 символов: латиница, цифры, _ или -.";
            case "limit" -> "<red>Достигнут лимит домов.";
            case "not-found" -> "<red>Дом не найден.";
            case "unsafe" -> "<red>Точка дома небезопасна. Телепортация отменена.";
            case "world" -> "<red>Мир, в котором находился дом, недоступен.";
            case "no-permission" -> "<red>Недостаточно прав.";
            default -> "<red>Не удалось выполнить операцию с домом. Подробности в консоли.";
        };
        message(sender, body);
    }

    private void warpMessage(CommandSender sender, String key, String name) {
        String body = switch (key) {
            case "set" -> "<green>✦ Варп <white>" + name + "</white> создан или обновлён.";
            case "delete" -> "<green>✦ Варп <white>" + name + "</white> удалён.";
            case "teleport" -> "<green>⌖ Телепортация на варп <white>" + name + "</white> выполнена.";
            case "empty" -> "<yellow>На сервере пока нет варпов. Используйте <white>/setwarp</white> для создания.";
            case "list" -> "<aqua>✦ Доступные варпы: <white>" + name + "</white>";
            case "invalid" -> "<red>Некорректное имя. Используйте 1–32 символа: латиница, цифры, _ или -.";
            case "not-found" -> "<red>Варп не найден.";
            case "unsafe" -> "<red>Точка варпа небезопасна. Телепортация отменена.";
            case "world" -> "<red>Мир, в котором находился варп, недоступен.";
            case "no-permission" -> "<red>Недостаточно прав.";
            default -> "<red>Не удалось выполнить операцию с варпом. Подробности в консоли.";
        };
        message(sender, body);
    }

    private boolean handleApiCommand(Player player, String cmd, String[] args) {
        boolean homeCommand = cmd.equals("sethome") || cmd.equals("home")
                || cmd.equals("delhome") || cmd.equals("homes");
        String entryType = homeCommand ? "HOME" : "WARP";

        if ((cmd.equals("home") || cmd.equals("homes")) && args.length == 0) {
            if (!player.hasPermission("prime.navigation.home.list")) {
                homeMessage(player, "no-permission", "");
                return true;
            }
            List<String> names = plugin.navigationBridge().entries(player, "HOME");
            if (names.isEmpty()) homeMessage(player, "empty", "");
            else if (cmd.equals("home") && names.size() == 1) {
                handleApiResult(player, cmd, names.get(0),
                        plugin.navigationBridge().execute(player, "TELEPORT_HOME", names.get(0)));
            } else homeMessage(player, "list", String.join(", ", names));
            return true;
        }

        if ((cmd.equals("warp") || cmd.equals("warps")) && args.length == 0) {
            if (!player.hasPermission("prime.navigation.warp.list")) {
                warpMessage(player, "no-permission", "");
                return true;
            }
            List<String> names = plugin.navigationBridge().entries(player, "WARP");
            if (names.isEmpty()) warpMessage(player, "empty", "");
            else warpMessage(player, "list", String.join(", ", names));
            return true;
        }

        String action;
        String argument = args.length == 0 ? null : args[0];
        switch (cmd) {
            case "sethome" -> {
                if (args.length > 1) { homeMessage(player, "invalid", ""); return true; }
                if (argument == null) argument = "home";
                action = "SET_HOME";
            }
            case "home" -> {
                if (args.length != 1) { homeMessage(player, "invalid", ""); return true; }
                action = "TELEPORT_HOME";
            }
            case "delhome" -> {
                if (args.length != 1) { homeMessage(player, "invalid", ""); return true; }
                action = "DELETE_HOME";
            }
            case "setwarp" -> {
                if (args.length != 1) { warpMessage(player, "invalid", ""); return true; }
                action = "SET_WARP";
            }
            case "warp" -> {
                if (args.length != 1) { warpMessage(player, "invalid", ""); return true; }
                action = "TELEPORT_WARP";
            }
            case "delwarp" -> {
                if (args.length != 1) { warpMessage(player, "invalid", ""); return true; }
                action = "DELETE_WARP";
            }
            default -> { return false; }
        }

        NavigationServiceBridge.Result result = plugin.navigationBridge().execute(player, action, argument);
        handleApiResult(player, cmd, argument, result);
        return true;
    }

    private void handleApiResult(Player player, String cmd, String name,
                                 NavigationServiceBridge.Result result) {
        String status = result == null ? "PROVIDER_UNAVAILABLE" : result.status();
        if ("SUCCESS".equals(status)) {
            switch (cmd) {
                case "sethome" -> homeMessage(player, "set", name);
                case "home" -> homeMessage(player, "teleport", "");
                case "delhome" -> homeMessage(player, "delete", name);
                case "setwarp" -> warpMessage(player, "set", name);
                case "warp" -> warpMessage(player, "teleport", name);
                case "delwarp" -> warpMessage(player, "delete", name);
                default -> { }
            }
            return;
        }

        String key = switch (status) {
            case "INVALID_ARGUMENT" -> "invalid";
            case "LIMIT_REACHED" -> "limit";
            case "NOT_FOUND" -> "not-found";
            case "NO_PERMISSION" -> "no-permission";
            case "UNSAFE_DESTINATION" -> "unsafe";
            case "WORLD_UNAVAILABLE" -> "world";
            default -> "error";
        };
        if (cmd.equals("sethome") || cmd.equals("home") || cmd.equals("delhome")) {
            homeMessage(player, key, "");
        } else {
            warpMessage(player, key, "");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);

        if (sender instanceof Player player && plugin.navigationBridge().isAvailable()) {
            return handleApiCommand(player, cmd, args);
        }

        if (Bukkit.getPluginManager().isPluginEnabled("P-NAVIGATION")) {
            StringBuilder call = new StringBuilder("p-navigation:").append(cmd);
            for (String arg : args) call.append(' ').append(arg);
            if (!Bukkit.dispatchCommand(sender, call.toString())) {
                message(sender, "<red>Не удалось передать команду активному провайдеру NAVI.");
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Эту команду может выполнить только игрок.");
            return true;
        }

        switch (cmd) {
            case "sethome" -> {
                if (!player.hasPermission("prime.navigation.home.set")) { homeMessage(player, "no-permission", ""); return true; }
                if (args.length > 1) { homeMessage(player, "invalid", ""); return true; }
                String name = args.length == 0 ? "home" : args[0];
                handleHome(player, plugin.homeManager().set(player, name), "set", name);
            }
            case "home" -> {
                if (!player.hasPermission("prime.navigation.home.teleport")) { homeMessage(player, "no-permission", ""); return true; }
                if (args.length == 0) {
                    List<String> homes = plugin.homeManager().list(player);
                    if (homes.size() == 1) handleHome(player, plugin.homeManager().teleport(player, homes.get(0)), "teleport", "");
                    else if (homes.isEmpty()) homeMessage(player, "empty", "");
                    else homeMessage(player, "list", String.join(", ", homes));
                } else if (args.length == 1) handleHome(player, plugin.homeManager().teleport(player, args[0]), "teleport", "");
                else homeMessage(player, "invalid", "");
            }
            case "delhome" -> {
                if (!player.hasPermission("prime.navigation.home.delete")) { homeMessage(player, "no-permission", ""); return true; }
                if (args.length != 1) { homeMessage(player, "invalid", ""); return true; }
                handleHome(player, plugin.homeManager().delete(player, args[0]), "delete", args[0]);
            }
            case "homes" -> {
                if (!player.hasPermission("prime.navigation.home.list")) { homeMessage(player, "no-permission", ""); return true; }
                List<String> homes = plugin.homeManager().list(player);
                if (homes.isEmpty()) homeMessage(player, "empty", "");
                else homeMessage(player, "list", String.join(", ", homes));
            }
            case "setwarp" -> {
                if (!player.hasPermission("prime.navigation.warp.set")) { warpMessage(player, "no-permission", ""); return true; }
                if (args.length != 1) { warpMessage(player, "invalid", ""); return true; }
                handleWarp(player, plugin.warpManager().set(player, args[0]), "set", args[0]);
            }
            case "warp" -> {
                if (!player.hasPermission("prime.navigation.warp.teleport")) { warpMessage(player, "no-permission", ""); return true; }
                if (args.length == 0) {
                    List<String> warps = plugin.warpManager().list();
                    if (warps.isEmpty()) warpMessage(player, "empty", "");
                    else warpMessage(player, "list", String.join(", ", warps));
                } else if (args.length == 1) handleWarp(player, plugin.warpManager().teleport(player, args[0]), "teleport", args[0]);
                else warpMessage(player, "invalid", "");
            }
            case "warps" -> {
                if (!player.hasPermission("prime.navigation.warp.list")) { warpMessage(player, "no-permission", ""); return true; }
                List<String> warps = plugin.warpManager().list();
                if (warps.isEmpty()) warpMessage(player, "empty", "");
                else warpMessage(player, "list", String.join(", ", warps));
            }
            case "delwarp" -> {
                if (!player.hasPermission("prime.navigation.warp.delete")) { warpMessage(player, "no-permission", ""); return true; }
                if (args.length != 1) { warpMessage(player, "invalid", ""); return true; }
                handleWarp(player, plugin.warpManager().delete(args[0]), "delete", args[0]);
            }
            default -> { return false; }
        }
        return true;
    }

    private void handleHome(Player player, HomeManager.Result result, String success, String name) {
        switch (result) {
            case SUCCESS -> homeMessage(player, success, name);
            case INVALID -> homeMessage(player, "invalid", "");
            case LIMIT -> homeMessage(player, "limit", "");
            case NOT_FOUND -> homeMessage(player, "not-found", "");
            case WORLD -> homeMessage(player, "world", "");
            case UNSAFE -> homeMessage(player, "unsafe", "");
            case ERROR -> homeMessage(player, "error", "");
        }
    }

    private void handleWarp(Player player, WarpManager.Result result, String success, String name) {
        switch (result) {
            case SUCCESS -> warpMessage(player, success, name);
            case INVALID -> warpMessage(player, "invalid", "");
            case NOT_FOUND -> warpMessage(player, "not-found", "");
            case WORLD -> warpMessage(player, "world", "");
            case UNSAFE -> warpMessage(player, "unsafe", "");
            case ERROR -> warpMessage(player, "error", "");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) return List.of();
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        String prefix = args[0].toLowerCase(Locale.ROOT);
        if (plugin.navigationBridge().isAvailable()) {
            String type = (cmd.equals("sethome") || cmd.equals("home") || cmd.equals("delhome"))
                    ? "HOME" : "WARP";
            if (cmd.equals("home") || cmd.equals("delhome")) {
                return plugin.navigationBridge().entries(player, type).stream()
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
            if (cmd.equals("warp") || cmd.equals("delwarp")) {
                return plugin.navigationBridge().entries(player, type).stream()
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
            return List.of();
        }
        if (Bukkit.getPluginManager().isPluginEnabled("P-NAVIGATION")) return List.of();
        if (cmd.equals("sethome")) return List.of("home").stream().filter(s -> s.startsWith(prefix)).toList();
        if (cmd.equals("home") || cmd.equals("delhome")) {
            return plugin.homeManager().list(player).stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (cmd.equals("warp") || cmd.equals("delwarp")) {
            return plugin.warpManager().list().stream().filter(s -> s.startsWith(prefix)).toList();
        }
        return List.of();
    }
}

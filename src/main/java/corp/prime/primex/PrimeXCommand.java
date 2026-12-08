package corp.prime.primex;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.*;

public final class PrimeXCommand implements CommandExecutor, TabCompleter {
    private final PrimeX plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();
    public PrimeXCommand(PrimeX plugin) { this.plugin = plugin; }

    private void send(CommandSender sender, String key) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        sender.sendMessage(mini.deserialize(prefix + " " + plugin.getConfig().getString("messages." + key, "<red>Message missing")));
    }
    private void send(CommandSender sender, String key, String target) {
        String prefix = plugin.getConfig().getString("settings.prefix", "");
        String body = plugin.getConfig().getString("messages." + key, "<red>Message missing").replace("%player%", target);
        sender.sendMessage(mini.deserialize(prefix + " " + body));
    }
    private boolean permit(CommandSender s, String permission) {
        if (s.hasPermission(permission)) return true;
        send(s, "no-permission"); return false;
    }
    private boolean playerOnly(CommandSender s) {
        if (s instanceof Player) return true;
        send(s, "players-only"); return false;
    }
    private Player find(CommandSender s, String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) send(s, "player-not-found");
        return p;
    }
    private void heal(Player p) {
        if (p.isDead()) return;
        double max = Objects.requireNonNull(p.getAttribute(Attribute.GENERIC_MAX_HEALTH)).getValue();
        p.setHealth(max); p.setFoodLevel(20); p.setSaturation(20f);
        p.setFireTicks(0); p.setFallDistance(0f);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("primex")) {
            if (!permit(sender, "primex.admin")) return true;
            if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
                for (String line : plugin.getConfig().getStringList("messages.help")) sender.sendMessage(mini.deserialize(line));
            } else if (args[0].equalsIgnoreCase("version")) {
                sender.sendMessage(mini.deserialize("<gradient:#00E5FF:#7C4DFF>PrimeX</gradient> <gray>v" + plugin.getDescription().getVersion()));
            } else sender.sendMessage(mini.deserialize("<red>Использование: /px help|version"));
            return true;
        }
        switch (name) {
            case "godmode" -> {
                if (args.length == 0) {
                    if (!permit(sender, "primex.godmode") || !playerOnly(sender)) return true;
                    Player p = (Player)sender; p.setInvulnerable(!p.isInvulnerable());
                    send(sender, p.isInvulnerable() ? "godmode-enabled" : "godmode-disabled");
                } else {
                    if (!permit(sender, "primex.godmode.others")) return true;
                    Player p = find(sender, args[0]); if (p == null) return true;
                    plugin.scheduler().run(p, () -> {
                        boolean enabled = !p.isInvulnerable();
                        p.setInvulnerable(enabled);
                        Runnable feedback = () -> send(sender, enabled ? "godmode-other-enabled" : "godmode-other-disabled", p.getName());
                        if (sender instanceof Player staff) plugin.scheduler().run(staff, feedback); else feedback.run();
                    });
                }
            }
            case "heal" -> {
                if (args.length == 0) {
                    if (!permit(sender, "primex.heal") || !playerOnly(sender)) return true;
                    heal((Player)sender); send(sender, "healed");
                } else {
                    if (!permit(sender, "primex.heal.others")) return true;
                    Player p = find(sender, args[0]); if (p != null) { plugin.scheduler().run(p, () -> heal(p)); send(sender, "healed-other", p.getName()); }
                }
            }
            case "kill" -> {
                if (!permit(sender, "primex.kill")) return true;
                if (args.length == 0) { sender.sendMessage("Использование: /kill <player>"); return true; }
                Player p = find(sender, args[0]); if (p != null) {
                    plugin.scheduler().run(p, () -> p.setHealth(0.0));
                    send(sender, "killed", p.getName());
                }
            }
            case "revive" -> {
                if (!permit(sender, "primex.revive")) return true;
                if (args.length == 0) { sender.sendMessage("Использование: /revive <player>"); return true; }
                Player p = find(sender, args[0]);
                if (p != null) {
                    plugin.scheduler().run(p, () -> {
                        if (p.isDead()) {
                            p.spigot().respawn();
                            plugin.scheduler().runLater(p, () -> { if (p.isOnline() && !p.isDead()) heal(p); }, 2L);
                        }
                    });
                    send(sender, "revived", p.getName());
                }
            }
            case "die" -> {
                if (!permit(sender, "primex.die") || !playerOnly(sender)) return true;
                ((Player)sender).setHealth(0.0); send(sender, "died");
            }
            case "maim" -> {
                if (!permit(sender, "primex.maim")) return true;
                if (args.length == 0) { sender.sendMessage("Использование: /maim <player>"); return true; }
                Player p = find(sender, args[0]);
                if (p != null) plugin.scheduler().run(p, () -> {
                    Runnable feedback = () -> send(sender, "maim-start", p.getName());
                    if (sender instanceof Player staff) plugin.scheduler().run(staff, feedback); else feedback.run();
                    p.sendMessage(mini.deserialize(plugin.getConfig().getString("settings.prefix", "") + " " + plugin.getConfig().getString("messages.maim-victim", "")));
                    maim(p);
                });
            }
            case "jesus" -> {
                if (!permit(sender, "primex.jesus") || !playerOnly(sender)) return true;
                JesusListener.toggle((Player)sender, plugin);
            }
            default -> { return false; }
        }
        return true;
    }

    private void maim(Player p) {
        double stop = plugin.getConfig().getDouble("settings.maim.stop-health", 4.0);
        double damage = plugin.getConfig().getDouble("settings.maim.damage-per-hit", 2.0);
        long delay = Math.max(1L, plugin.getConfig().getLong("settings.maim.hit-interval-ticks", 10L));
        plugin.scheduler().runLater(p, () -> {
            if (!p.isOnline() || p.isDead() || p.getHealth() <= stop) return;
            p.damage(Math.min(damage, Math.max(0.0, p.getHealth() - stop)));
            if (!p.isDead() && p.getHealth() > stop) maim(p);
        }, delay);
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String n = command.getName().toLowerCase(Locale.ROOT);
        if (n.equals("primex") && args.length == 1) return List.of("help","version");
        if (Set.of("godmode","heal","kill","revive","maim").contains(n) && args.length == 1)
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(x -> x.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        return Collections.emptyList();
    }
}
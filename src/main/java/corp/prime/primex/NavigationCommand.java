package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.List;
import java.util.Locale;

public final class NavigationCommand implements CommandExecutor,TabCompleter {
    private final PrimeX plugin;
    public NavigationCommand(PrimeX plugin){this.plugin=plugin;}
    private void msg(CommandSender s,String k,String n){
        String b=switch(k){
            case "set"->"<green>⌂ Дом <white>"+n+"</white> сохранён.";
            case "delete"->"<green>⌂ Дом <white>"+n+"</white> удалён.";
            case "teleport"->"<green>⌖ Телепортация домой выполнена.";
            case "empty"->"<yellow>У вас пока нет сохранённых домов. Используйте <white>/sethome</white>.";
            case "list"->"<aqua>⌂ Ваши дома: <white>"+n+"</white>";
            case "invalid"->"<red>Некорректное имя. Используйте 1–16 символов: латиница, цифры, _ или -.";
            case "limit"->"<red>Достигнут лимит домов.";
            case "not-found"->"<red>Дом не найден.";
            case "unsafe"->"<red>Точка дома небезопасна. Телепортация отменена.";
            case "world"->"<red>Мир, в котором находился дом, недоступен.";
            case "no-permission"->"<red>Недостаточно прав.";
            default->"<red>Не удалось выполнить операцию с домом. Подробности в консоли.";
        };
        s.sendMessage(plugin.miniMessage().deserialize(plugin.getConfig().getString("settings.prefix","")+" "+b));
    }
    @Override public boolean onCommand(CommandSender s,Command c,String label,String[] a){
        if(!(s instanceof Player p)){s.sendMessage("Эту команду может выполнить только игрок.");return true;}
        String cmd=c.getName().toLowerCase(Locale.ROOT);
        if(Bukkit.getPluginManager().isPluginEnabled("P-NAVIGATION")){
            StringBuilder call=new StringBuilder("p-navigation:").append(cmd); for(String arg:a)call.append(' ').append(arg);
            if(!Bukkit.dispatchCommand(p,call.toString()))msg(p,"error",""); return true;
        }
        switch(cmd){
            case "sethome"->{if(!p.hasPermission("prime.navigation.home.set")){msg(p,"no-permission","");return true;} if(a.length>1){msg(p,"invalid","");return true;} String n=a.length==0?"home":a[0]; done(p,plugin.homeManager().set(p,n),"set",n);}
            case "home"->{if(!p.hasPermission("prime.navigation.home.teleport")){msg(p,"no-permission","");return true;} if(a.length==0){List<String> h=plugin.homeManager().list(p);if(h.size()==1)done(p,plugin.homeManager().teleport(p,h.get(0)),"teleport","");else if(h.isEmpty())msg(p,"empty","");else msg(p,"list",String.join(", ",h));}else if(a.length==1)done(p,plugin.homeManager().teleport(p,a[0]),"teleport","");else msg(p,"invalid","");}
            case "delhome"->{if(!p.hasPermission("prime.navigation.home.delete")){msg(p,"no-permission","");return true;}if(a.length!=1){msg(p,"invalid","");return true;}done(p,plugin.homeManager().delete(p,a[0]),"delete",a[0]);}
            case "homes"->{if(!p.hasPermission("prime.navigation.home.list")){msg(p,"no-permission","");return true;}List<String> h=plugin.homeManager().list(p);if(h.isEmpty())msg(p,"empty","");else msg(p,"list",String.join(", ",h));}
            default->{return false;}
        }return true;
    }
    private void done(Player p,HomeManager.Result r,String success,String n){switch(r){case SUCCESS->msg(p,success,n);case INVALID->msg(p,"invalid","");case LIMIT->msg(p,"limit","");case NOT_FOUND->msg(p,"not-found","");case WORLD->msg(p,"world","");case UNSAFE->msg(p,"unsafe","");case ERROR->msg(p,"error","");}}
    @Override public List<String> onTabComplete(CommandSender s,Command c,String a,String[] args){
        if(!(s instanceof Player p)||args.length!=1||Bukkit.getPluginManager().isPluginEnabled("P-NAVIGATION"))return List.of();
        String cmd=c.getName().toLowerCase(Locale.ROOT); if(cmd.equals("sethome"))return List.of("home").stream().filter(v->v.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if(cmd.equals("home")||cmd.equals("delhome"))return plugin.homeManager().list(p).stream().filter(v->v.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();return List.of();
    }
}
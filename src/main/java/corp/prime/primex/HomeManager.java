package corp.prime.primex;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

public final class HomeManager {
    private final PrimeX plugin;
    private final File file;
    private final YamlConfiguration data;
    public HomeManager(PrimeX plugin) {
        this.plugin=plugin; this.file=new File(plugin.getDataFolder(),"homes.yml");
        if(!plugin.getDataFolder().exists()&&!plugin.getDataFolder().mkdirs()) throw new IllegalStateException("Could not create PrimeX data folder");
        this.data=YamlConfiguration.loadConfiguration(file);
    }
    public Result set(Player p,String raw) {
        String n=normalize(raw); if(n==null)return Result.INVALID;
        String base=p.getUniqueId().toString(); ConfigurationSection s=data.getConfigurationSection(base);
        boolean exists=s!=null&&s.contains(n); int max=Math.max(1,plugin.getConfig().getInt("settings.homes.max-homes",3));
        if(!exists&&(s==null?0:s.getKeys(false).size())>=max&&!p.hasPermission("prime.navigation.home.bypass.limit"))return Result.LIMIT;
        Location l=p.getLocation(); String path=base+"."+n;
        data.set(path+".world",l.getWorld().getName()); data.set(path+".x",l.getX()); data.set(path+".y",l.getY()); data.set(path+".z",l.getZ()); data.set(path+".yaw",l.getYaw()); data.set(path+".pitch",l.getPitch());
        return save()?Result.SUCCESS:Result.ERROR;
    }
    public Result delete(Player p,String raw) {
        String n=normalize(raw); if(n==null)return Result.INVALID; String path=p.getUniqueId()+"."+n;
        if(!data.contains(path))return Result.NOT_FOUND; data.set(path,null); return save()?Result.SUCCESS:Result.ERROR;
    }
    public Result teleport(Player p,String raw) {
        String n=normalize(raw); if(n==null)return Result.INVALID; String path=p.getUniqueId()+"."+n;
        if(!data.contains(path))return Result.NOT_FOUND; World w=Bukkit.getWorld(data.getString(path+".world","")); if(w==null)return Result.WORLD;
        Location l=new Location(w,data.getDouble(path+".x"),data.getDouble(path+".y"),data.getDouble(path+".z"),(float)data.getDouble(path+".yaw"),(float)data.getDouble(path+".pitch"));
        if(plugin.getConfig().getBoolean("settings.homes.prevent-unsafe-destinations",true)&&!safe(l))return Result.UNSAFE;
        return p.teleport(l)?Result.SUCCESS:Result.ERROR;
    }
    public List<String> list(Player p) {
        ConfigurationSection s=data.getConfigurationSection(p.getUniqueId().toString()); return s==null?List.of():s.getKeys(false).stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
    private boolean safe(Location l) {
        int x=l.getBlockX(),y=l.getBlockY(),z=l.getBlockZ(); if(y<=l.getWorld().getMinHeight()||y+1>=l.getWorld().getMaxHeight())return false;
        var feet=l.getWorld().getBlockAt(x,y,z); var head=l.getWorld().getBlockAt(x,y+1,z); var floor=l.getWorld().getBlockAt(x,y-1,z);
        return feet.isPassable()&&head.isPassable()&&floor.getType().isSolid()&&!feet.isLiquid()&&!head.isLiquid();
    }
    private String normalize(String raw){return raw!=null&&raw.matches("[A-Za-z0-9_-]{1,16}")?raw.toLowerCase(Locale.ROOT):null;}
    private boolean save(){try{data.save(file);return true;}catch(IOException e){plugin.getLogger().severe("Could not save homes.yml: "+e.getMessage());return false;}}
    public enum Result{SUCCESS,INVALID,LIMIT,NOT_FOUND,WORLD,UNSAFE,ERROR}
}
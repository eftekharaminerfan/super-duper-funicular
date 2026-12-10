package com.erfan.donutstyle;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;
import java.util.UUID;
public class FileStore {
 private final File file; private final YamlConfiguration data;
 public FileStore(DonutStyleEconomy plugin){file=new File(plugin.getDataFolder(),"shards.yml"); if(!file.exists())try{plugin.getDataFolder().mkdirs();file.createNewFile();}catch(IOException ignored){} data=YamlConfiguration.loadConfiguration(file);}
 public long get(UUID id){return data.getLong("balances."+id,0);}
 public void set(UUID id,long value){data.set("balances."+id,Math.max(0,value));save();}
 public void save(){try{data.save(file);}catch(IOException e){e.printStackTrace();}}
}
package com.erfan.donutstyle;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class DonutStyleEconomy extends JavaPlugin implements Listener, CommandExecutor {
    private Economy economy;
    private final Map<UUID, Long> miningCooldown = new HashMap<>();
    private FileStore shards;
    private final String MONEY_TITLE = ChatColor.DARK_GRAY + "Quick Buy";
    private final String SHARD_TITLE = ChatColor.DARK_PURPLE + "Shard Shop";
    private final String SELL_TITLE = ChatColor.DARK_GREEN + "Sell Items";

    @Override public void onEnable() {
        saveDefaultConfig();
        shards = new FileStore(this);
        if (!setupEconomy()) getLogger().warning("Vault economy not found. Install Vault and an economy provider such as EssentialsX.");
        for (String c : List.of("shop","sell","shardshop","shards")) getCommand(c).setExecutor(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("DonutStyleEconomy enabled.");
    }
    private boolean setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false; economy = rsp.getProvider(); return economy != null;
    }
    @Override public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        String c=cmd.getName().toLowerCase(Locale.ROOT);
        if(c.equals("shop")) { if(s instanceof Player p) openShop(p,0); else s.sendMessage("Players only."); return true; }
        if(c.equals("sell")) { if(s instanceof Player p) openSell(p); else s.sendMessage("Players only."); return true; }
        if(c.equals("shardshop")) { if(s instanceof Player p) openShardShop(p,0); else s.sendMessage("Players only."); return true; }
        if(c.equals("shards")) {
            if(a.length==0 || a[0].equalsIgnoreCase("balance")) {
                if(s instanceof Player p) p.sendMessage(color("&dYou have &f"+shards.get(p.getUniqueId())+" Shards&d."));
                else s.sendMessage("Use /shards give <player> <amount> or take.");
                return true;
            }
            if(!s.hasPermission("donutstyle.admin")) { s.sendMessage(color("&cNo permission.")); return true; }
            if(a.length==3 && (a[0].equalsIgnoreCase("give")||a[0].equalsIgnoreCase("take"))) {
                Player target=Bukkit.getPlayerExact(a[1]); if(target==null){s.sendMessage("Player must be online.");return true;}
                try { long n=Math.max(0,Long.parseLong(a[2])); long v=shards.get(target.getUniqueId());
                    shards.set(target.getUniqueId(), a[0].equalsIgnoreCase("give")?v+n:Math.max(0,v-n));
                    s.sendMessage(color("&aUpdated "+target.getName()+"'s Shards.")); target.sendMessage(color("&dYour Shard balance is now &f"+shards.get(target.getUniqueId())+"&d."));
                } catch(NumberFormatException ex){s.sendMessage("Amount must be a whole number.");}
                return true;
            }
            s.sendMessage("Usage: /shards [balance|give <player> <amount>|take <player> <amount>]"); return true;
        }
        return true;
    }
    private void openShop(Player p,int page) {
        List<String> keys=new ArrayList<>(getConfig().getConfigurationSection("money-shop").getKeys(false));
        Inventory inv=Bukkit.createInventory(null,54,MONEY_TITLE);
        int start=page*45;
        for(int i=0;i<45 && start+i<keys.size();i++){
            String key=keys.get(start+i); ConfigurationSection sec=getConfig().getConfigurationSection("money-shop."+key);
            ItemStack item=makeItem(sec.getString("material","STONE"),sec.getString("name",key),sec.getStringList("lore"));
            ItemMeta m=item.getItemMeta(); List<String> lore=m.hasLore()?m.getLore():new ArrayList<>(); lore.add(color("&6Price: &f$"+sec.getDouble("price"))); lore.add(color("&eClick to purchase")); m.setLore(lore); item.setItemMeta(m); inv.setItem(i,item);
        }
        inv.setItem(49,button(Material.GOLD_INGOT,"&6Your balance",List.of("&f$"+(economy==null?"Unavailable":String.format("%.2f",economy.getBalance(p))))));
        if(page>0) inv.setItem(45,button(Material.ARROW,"&ePrevious page",List.of("&7Click")));
        if(start+45<keys.size()) inv.setItem(53,button(Material.ARROW,"&eNext page",List.of("&7Click")));
        p.openInventory(inv);
    }
    private void openShardShop(Player p,int page) {
        List<String> keys=new ArrayList<>(getConfig().getConfigurationSection("shard-shop").getKeys(false));
        Inventory inv=Bukkit.createInventory(null,54,SHARD_TITLE); int start=page*45;
        for(int i=0;i<45 && start+i<keys.size();i++){
            String key=keys.get(start+i); ConfigurationSection sec=getConfig().getConfigurationSection("shard-shop."+key);
            ItemStack item=makeItem(sec.getString("material","NETHERITE_INGOT"),sec.getString("name",key),sec.getStringList("lore"));
            ItemMeta m=item.getItemMeta(); List<String> lore=m.hasLore()?m.getLore():new ArrayList<>(); lore.add(color("&5"+sec.getLong("price")+" Shards")); lore.add(color("&dClick to purchase")); m.setLore(lore); item.setItemMeta(m); inv.setItem(i,item);
        }
        inv.setItem(49,button(Material.AMETHYST_SHARD,"&dYour Shards",List.of("&f"+shards.get(p.getUniqueId()))));
        if(page>0) inv.setItem(45,button(Material.ARROW,"&ePrevious page",List.of("&7Click")));
        if(start+45<keys.size()) inv.setItem(53,button(Material.ARROW,"&eNext page",List.of("&7Click")));
        p.openInventory(inv);
    }
    private void openSell(Player p) {
        Inventory inv=Bukkit.createInventory(null,54,SELL_TITLE);
        int slot=0;
        for(ItemStack stack:p.getInventory().getStorageContents()) if(stack!=null && stack.getType()!=Material.AIR && slot<45) {
            ItemStack display=stack.clone(); ItemMeta m=display.getItemMeta(); List<String> lore=m.hasLore()?m.getLore():new ArrayList<>();
            double price=getConfig().getDouble("sell-prices."+stack.getType().name(),0);
            lore.add(color("&aSell price each: &f$"+price)); lore.add(color("&eClick to sell this stack")); m.setLore(lore); display.setItemMeta(m); inv.setItem(slot++,display);
        }
        inv.setItem(49,button(Material.EMERALD,"&aSell all eligible items",List.of("&7Sells all items with a configured price","&eClick to confirm")));
        p.openInventory(inv);
    }
    @EventHandler public void click(InventoryClickEvent e) {
        if(!(e.getWhoClicked() instanceof Player p)) return;
        String title=e.getView().getTitle();
        if(!title.equals(MONEY_TITLE)&&!title.equals(SHARD_TITLE)&&!title.equals(SELL_TITLE)) return;
        e.setCancelled(true); if(e.getClickedInventory()==null || e.getClickedInventory()!=e.getView().getTopInventory()) return;
        int slot=e.getRawSlot();
        if(title.equals(SELL_TITLE)) {
            if(slot==49){sellAll(p);openSell(p);return;}
            ItemStack shown=e.getCurrentItem(); if(shown==null||shown.getType()==Material.AIR)return;
            sellType(p,shown.getType(),p.getInventory().all(shown.getType()).values().stream().mapToInt(ItemStack::getAmount).sum()); openSell(p); return;
        }
        if(slot==45){ if(title.equals(MONEY_TITLE))openShop(p,0);else openShardShop(p,0);return; }
        if(slot==53){ if(title.equals(MONEY_TITLE))openShop(p,1);else openShardShop(p,1);return; }
        if(slot>=45)return;
        List<String> keys=new ArrayList<>(getConfig().getConfigurationSection(title.equals(MONEY_TITLE)?"money-shop":"shard-shop").getKeys(false));
        int idx=slot; if(idx>=keys.size())return; String key=keys.get(idx);
        ConfigurationSection sec=getConfig().getConfigurationSection((title.equals(MONEY_TITLE)?"money-shop.":"shard-shop.")+key);
        int amount=Math.max(1,sec.getInt("amount",1)); ItemStack purchase=makeItem(sec.getString("material","STONE"),sec.getString("name",key),List.of());
        purchase.setAmount(Math.min(amount,purchase.getMaxStackSize()));
        if(title.equals(MONEY_TITLE)) {
            if(economy==null){p.sendMessage(color("&cMoney economy unavailable."));return;}
            double price=sec.getDouble("price"); if(economy.getBalance(p)<price){p.sendMessage(color("&cNot enough money."));return;}
            if(!hasRoom(p,purchase)){p.sendMessage(color("&cNot enough inventory space."));return;}
            economy.withdrawPlayer(p,price); p.getInventory().addItem(purchase); p.sendMessage(color("&aPurchased for $"+price));
        } else {
            long price=sec.getLong("price"); if(shards.get(p.getUniqueId())<price){p.sendMessage(color("&cNot enough Shards."));return;}
            if(!hasRoom(p,purchase)){p.sendMessage(color("&cNot enough inventory space."));return;}
            shards.set(p.getUniqueId(),shards.get(p.getUniqueId())-price); p.getInventory().addItem(purchase); p.sendMessage(color("&dPurchased for "+price+" Shards."));
        }
    }
    private void sellAll(Player p){ for(ItemStack it:p.getInventory().getStorageContents()) if(it!=null&&it.getType()!=Material.AIR) sellType(p,it.getType(),it.getAmount()); }
    private void sellType(Player p,Material mat,int amount){
        double unit=getConfig().getDouble("sell-prices."+mat.name(),0); if(unit<=0||amount<=0){p.sendMessage(color("&cThis item cannot be sold."));return;}
        int removed=0; for(ItemStack it:p.getInventory().getStorageContents()) if(it!=null&&it.getType()==mat){removed+=it.getAmount();p.getInventory().remove(it);}
        if(economy!=null){double total=unit*removed;economy.depositPlayer(p,total);p.sendMessage(color("&aSold "+removed+" "+mat.name()+" for $"+String.format("%.2f",total)));}
    }
    private ItemStack makeItem(String material,String name,List<String> lore){
        Material mat=Material.matchMaterial(material); ItemStack it=new ItemStack(mat==null?Material.STONE:mat); ItemMeta m=it.getItemMeta();
        m.setDisplayName(color("&f"+name)); if(lore!=null&&!lore.isEmpty())m.setLore(lore.stream().map(this::color).toList()); it.setItemMeta(m); return it;
    }
    private ItemStack button(Material mat,String name,List<String> lore){return makeItem(mat.name(),name,lore);}
    private boolean hasRoom(Player p,ItemStack item){return p.getInventory().firstEmpty()!=-1 || Arrays.stream(p.getInventory().getStorageContents()).anyMatch(i->i!=null&&i.isSimilar(item)&&i.getAmount()<i.getMaxStackSize());}
    private String color(String s){return ChatColor.translateAlternateColorCodes('&',s==null?"":s);}
    @EventHandler public void kill(PlayerDeathEvent e){
        Player victim=e.getEntity(), killer=victim.getKiller(); if(killer==null)return;
        long reward=getConfig().getLong("rewards.pvp-kill",5); if(reward>0){shards.set(killer.getUniqueId(),shards.get(killer.getUniqueId())+reward);killer.sendMessage(color("&d+ "+reward+" Shards &7for killing "+victim.getName()));}
    }
    @EventHandler public void mine(BlockBreakEvent e){
        Player p=e.getPlayer(); if(!getConfig().getBoolean("rewards.mining.enabled",true))return;
        String mat=e.getBlock().getType().name(); if(!getConfig().getStringList("rewards.mining.blocks").contains(mat))return;
        long now=System.currentTimeMillis(); long cd=getConfig().getLong("rewards.mining.cooldown-seconds",30)*1000;
        if(now-miningCooldown.getOrDefault(p.getUniqueId(),0L)<cd)return;
        int chance=getConfig().getInt("rewards.mining.chance-percent",20); if(ThreadLocalRandom.current().nextInt(100)>=chance)return;
        long reward=getConfig().getLong("rewards.mining.amount",1); shards.set(p.getUniqueId(),shards.get(p.getUniqueId())+reward); miningCooldown.put(p.getUniqueId(),now);
        p.sendMessage(color("&d+ "+reward+" Shard &7for mining."));
    }
    @Override public void onDisable(){if(shards!=null)shards.save();}
}
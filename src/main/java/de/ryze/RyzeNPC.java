package de.ryze;

import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class RyzeNPC extends JavaPlugin implements Listener {
    private NamespacedKey key;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        key = new NamespacedKey(this, "typ");
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, this::look, 20, 2);
    }

    /** NPCs schauen den naechsten Spieler in 8 Bloecken an. */
    private void look() {
        Set<Entity> done = new HashSet<>();
        for (Player p : getServer().getOnlinePlayers())
            for (Entity e : p.getNearbyEntities(8, 5, 8)) {
                if (!(e instanceof LivingEntity v) || type(v) == null || !done.add(v)) continue;
                Player nearest = p;
                for (Player other : v.getWorld().getPlayers())
                    if (other.getGameMode() != GameMode.SPECTATOR && other.getLocation()
                            .distanceSquared(v.getLocation()) < nearest.getLocation().distanceSquared(v.getLocation()))
                        nearest = other;
                if (nearest.getGameMode() == GameMode.SPECTATOR) continue;
                Location dir = v.getEyeLocation();
                dir.setDirection(nearest.getEyeLocation().toVector().subtract(dir.toVector()));
                v.setRotation(dir.getYaw(), dir.getPitch());
            }
    }

    /** Gibt dem NPC den Skin eines zufaelligen Spielers aus der Liste "skins". */
    private void randomSkin(Mannequin npc) {
        List<String> skins = getConfig().getStringList("skins");
        if (skins.isEmpty()) return;
        String name = skins.get(ThreadLocalRandom.current().nextInt(skins.size()));
        npc.setProfile(ResolvableProfile.resolvableProfile().name(name).build());
    }

    private String type(Entity e) {
        return e.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        if (!(sender instanceof Player p)) return true;
        if (a.length == 2 && a[0].equalsIgnoreCase("create") && getConfig().contains("npcs." + a[1])) {
            Location loc = p.getLocation();
            loc.setPitch(0);
            Mannequin v = p.getWorld().spawn(loc, Mannequin.class, npc -> {
                npc.setImmovable(true);
                npc.setDescription(null); // sonst steht "NPC" unter dem Namen
                randomSkin(npc);
                npc.setInvulnerable(true);
                npc.setSilent(true);
                npc.setCollidable(false);
                npc.setPersistent(true);
                npc.setCustomName(ChatColor.translateAlternateColorCodes('&',
                        getConfig().getString("npcs." + a[1] + ".name", a[1])));
                npc.setCustomNameVisible(true);
                npc.getPersistentDataContainer().set(key, PersistentDataType.STRING, a[1]);
            });
            v.setRotation(loc.getYaw(), 0);
            p.sendMessage("§aNPC erstellt. Er schaut in deine Blickrichtung.");
        } else if (a.length == 1 && a[0].equalsIgnoreCase("remove")) {
            Entity target = p.getTargetEntity(5);
            if (target == null || type(target) == null) p.sendMessage("§cSchau einen NPC an.");
            else { target.remove(); p.sendMessage("§aNPC entfernt."); }
        } else {
            var npcs = getConfig().getConfigurationSection("npcs");
            p.sendMessage("§e/rnpc create <typ>  oder  /rnpc remove");
            if (npcs != null) p.sendMessage("§7Typen: " + String.join(", ", npcs.getKeys(false)));
        }
        return true;
    }

    @EventHandler
    public void interact(PlayerInteractEntityEvent e) {
        String type = type(e.getRightClicked());
        if (type == null) return;
        e.setCancelled(true); // kein Handelsfenster
        if (e.getHand() != EquipmentSlot.HAND) return;
        String command = getConfig().getString("npcs." + type + ".befehl");
        Player p = e.getPlayer();
        for (String line : getConfig().getStringList("npcs." + type + ".text"))
            p.sendMessage(ChatColor.translateAlternateColorCodes('&', line));
        // einen Tick spaeter, damit sich das Menue sauber oeffnet
        if (command != null) getServer().getScheduler().runTask(this, () -> p.performCommand(command));
    }

    @EventHandler
    public void damage(EntityDamageEvent e) {
        if (type(e.getEntity()) != null) e.setCancelled(true);
    }
}

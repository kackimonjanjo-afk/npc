package de.npc;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class Main extends JavaPlugin implements Listener {

    /** Echte Minecraft-Namen, deren Skins zufällig benutzt werden. */
    static final List<String> SKINS = List.of(
            "Notch", "jeb_", "Dinnerbone", "Grumm", "Technoblade", "Dream", "Sapnap",
            "GeorgeNotFound", "Ph1LzA", "Skeppy", "TommyInnit", "Quackity", "Badboyhalo",
            "Antfrost", "Captainsparklez", "PopularMMOs", "Preston", "Fundy", "Tubbo", "Ranboo");

    final Random random = new Random();
    File file;
    YamlConfiguration data;

    @Override
    public void onEnable() {
        file = new File(getDataFolder(), "data.yml");
        data = YamlConfiguration.loadConfiguration(file);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() { save(); }

    void save() {
        try { data.save(file); }
        catch (IOException e) { getLogger().severe("Speichern fehlgeschlagen: " + e.getMessage()); }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        if (!(sender instanceof Player p)) return true;
        if (!p.isOp()) { p.sendMessage("§cKeine Rechte."); return true; }
        if (a.length >= 2 && a[0].equalsIgnoreCase("add")) {
            spawnNpc(p, String.join(" ", Arrays.copyOfRange(a, 1, a.length)));
        } else if (a.length == 2 && a[0].equalsIgnoreCase("remove")) {
            removeNpc(p, a[1]);
        } else {
            p.sendMessage("§e/npc add <befehl>  §7(z.B. shop, sell, ah, order, rtp overworld, rtpq overworld)");
            p.sendMessage("§e/npc remove <id>");
        }
        return true;
    }

    void spawnNpc(Player p, String action) {
        String skin = SKINS.get(random.nextInt(SKINS.size()));
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, skin);
        npc.getOrAddTrait(SkinTrait.class).setSkinName(skin);
        npc.spawn(p.getLocation());
        data.set("npc." + npc.getId(), action);
        save();
        p.sendMessage("§aNPC erstellt (ID " + npc.getId() + ", Skin " + skin + ", Aktion /" + action + ")");
    }

    void removeNpc(Player p, String idText) {
        int id;
        try { id = Integer.parseInt(idText); }
        catch (NumberFormatException ex) { p.sendMessage("§cUngültige ID."); return; }
        NPC npc = CitizensAPI.getNPCRegistry().getById(id);
        if (npc == null) { p.sendMessage("§cKein NPC mit dieser ID."); return; }
        npc.destroy();
        data.set("npc." + id, null);
        save();
        p.sendMessage("§eNPC " + id + " entfernt.");
    }

    /** Rechtsklick auf einen NPC führt den gespeicherten Befehl als Spieler aus. */
    @EventHandler
    public void onRightClick(NPCRightClickEvent e) {
        String action = data.getString("npc." + e.getNPC().getId());
        if (action == null) return;
        e.getClicker().performCommand(action);
    }
}

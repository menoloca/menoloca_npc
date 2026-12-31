package ru.catsarmy;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class CatsArmy extends JavaPlugin implements Listener {
    private static final String[] GUARDS = {
        "Kreyz","Vexor","Zyntax","Rivenx","Nyxen","Kyro","Draxen","Slyth","Tornix","Vortexa",
        "Lunaris","VelvetSky","Aetheris","Solstice","Mistral","Cinder","Frostbyte","EchoWave","Zephyr","Nightfall",
        "BladeRunner","GrimReaper","ToxicVibe","ShadowFang","IronClad","RageQuit","VenomStrike","SkullCrusher","CritMaster","TotemPop"
    };
    private final Map<UUID, List<String>> armies = new ConcurrentHashMap<>();
    private final Map<UUID, Long> kitCooldown = new ConcurrentHashMap<>();
    private final Map<String, UUID> ownersByBot = new ConcurrentHashMap<>();
    private final Set<UUID> miningMode = ConcurrentHashMap.newKeySet();
    private Object nmsServer;
    private Class<?> botManager;
    private boolean apiReady;

    @Override public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        if (Bukkit.getPluginManager().getPlugin("VexBot") == null) {
            getLogger().severe("VexBot is not installed. CatsArmy requires VexBot 3.4.12 for Paper 1.21.11.");
        } else {
            try {
                Object craftServer = Bukkit.getServer();
                nmsServer = craftServer.getClass().getMethod("getServer").invoke(craftServer);
                botManager = Class.forName("vexbot.bot.BotManager");
                apiReady = true;
                getLogger().info("Connected to VexBot API.");
            } catch (ReflectiveOperationException ex) {
                getLogger().severe("Cannot connect to VexBot API: " + ex.getMessage());
            }
        }
        getLogger().info("CatsArmy enabled.");
    }

    @Override public void onDisable() {
        for (List<String> bots : armies.values()) for (String bot : bots) despawn(bot);
        armies.clear(); ownersByBot.clear();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player owner)) { sender.sendMessage("Only players can use this command."); return true; }
        if (!owner.hasPermission("catsarmy.use")) { owner.sendMessage(ChatColor.RED + "Нет прав."); return true; }
        if (!apiReady) { owner.sendMessage(ChatColor.RED + "VexBot не найден или его API недоступен."); return true; }
        if (args.length == 0) {
            if (armies.containsKey(owner.getUniqueId())) dismiss(owner);
            else summon(owner);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "kit" -> giveKit(owner);
            case "loot" -> owner.sendMessage(ChatColor.YELLOW + "Сбор добычи будет добавлен после проверки инвентарей NPC VexBot.");
            case "lor" -> {
                if (miningMode.remove(owner.getUniqueId())) owner.sendMessage(ChatColor.YELLOW + "Режим добычи остановлен. Армия возвращается к владельцу.");
                else { miningMode.add(owner.getUniqueId()); owner.sendMessage(ChatColor.GREEN + "Режим добычи включён. Полёт и добыча руд требуют отдельного модуля навигации/копания."); }
            }
            default -> owner.sendMessage(ChatColor.YELLOW + "Использование: /cats, /cats kit, /cats loot, /cats lor");
        }
        return true;
    }

    private void summon(Player owner) {
        List<String> spawned = new ArrayList<>();
        Location base = owner.getLocation();
        for (int i = 0; i < GUARDS.length; i++) {
            double angle = (Math.PI * 2.0 * i) / GUARDS.length;
            double x = base.getX() + Math.cos(angle) * 2.5;
            double z = base.getZ() + Math.sin(angle) * 2.5;
            String name = uniqueName(GUARDS[i]);
            if (spawn(name, x, base.getY(), z, base.getYaw())) {
                spawned.add(name); ownersByBot.put(name.toLowerCase(Locale.ROOT), owner.getUniqueId());
                setFollow(name, owner.getName());
            }
        }
        if (spawned.isEmpty()) owner.sendMessage(ChatColor.RED + "VexBot не создал охранников. Проверь лимит ботов и консоль сервера.");
        else {
            armies.put(owner.getUniqueId(), spawned);
            owner.sendMessage(ChatColor.GREEN + "CATS: создано охранников " + spawned.size() + "/30.");
        }
    }

    private String uniqueName(String wanted) {
        String candidate = wanted;
        int suffix = 1;
        while (isBot(candidate)) candidate = wanted.substring(0, Math.min(wanted.length(), 12)) + suffix++;
        return candidate;
    }

    private void dismiss(Player owner) {
        List<String> bots = armies.remove(owner.getUniqueId());
        if (bots != null) for (String bot : bots) { despawn(bot); ownersByBot.remove(bot.toLowerCase(Locale.ROOT)); }
        owner.sendMessage(ChatColor.YELLOW + "Армия CATS распущена.");
    }

    private boolean spawn(String name, double x, double y, double z, float yaw) {
        try {
            Method m = botManager.getMethod("spawn", Class.forName("net.minecraft.server.MinecraftServer"), String.class, double.class, double.class, double.class, float.class, float.class, String.class);
            return (boolean) m.invoke(null, nmsServer, name, x, y, z, yaw, 0.0f, "");
        } catch (ReflectiveOperationException ex) { getLogger().warning("Spawn failed for " + name + ": " + ex.getMessage()); return false; }
    }
    private void despawn(String name) { invokeBotManager("kill", new Class<?>[]{Class.forName("net.minecraft.server.MinecraftServer"), String.class}, nmsServer, name); }
    private boolean isBot(String name) {
        try { return (boolean) botManager.getMethod("isTrackedBotName", String.class).invoke(null, name); }
        catch (ReflectiveOperationException ex) { return false; }
    }
    private void setFollow(String bot, String owner) { invokeBotManager("setFollowTarget", new Class<?>[]{String.class, String.class}, bot, owner); }
    private void attack(String bot, String target) { invokeBotManager("setAttackTarget", new Class<?>[]{String.class, String.class}, bot, target); }
    private void invokeBotManager(String method, Class<?>[] types, Object... args) {
        try { botManager.getMethod(method, types).invoke(null, args); }
        catch (ReflectiveOperationException ex) { getLogger().warning("VexBot call " + method + " failed: " + ex.getMessage()); }
    }

    @EventHandler public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (event.getEntity() instanceof Player victim) {
            UUID ownerId = ownersByBot.get(victim.getName().toLowerCase(Locale.ROOT));
            if (ownerId != null) {
                List<String> army = armies.get(ownerId);
                if (army != null) for (String bot : army) attack(bot, attacker.getName());
            }
            List<String> ownerArmy = armies.get(attacker.getUniqueId());
            if (ownerArmy != null && !ownersByBot.containsKey(victim.getName().toLowerCase(Locale.ROOT)))
                for (String bot : ownerArmy) attack(bot, victim.getName());
        }
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        // Keep bots alive on disconnect; the owner can reconnect and dismiss them.
    }

    private void giveKit(Player owner) {
        long now = System.currentTimeMillis();
        long ready = kitCooldown.getOrDefault(owner.getUniqueId(), 0L);
        if (ready > now) { owner.sendMessage(ChatColor.RED + "Перезарядка кита: " + ((ready - now + 999) / 1000) + " сек."); return; }
        kitCooldown.put(owner.getUniqueId(), now + 300_000L);
        owner.getInventory().addItem(new ItemStack(Material.NETHERITE_SWORD), new ItemStack(Material.NETHERITE_AXE),
            new ItemStack(Material.ELYTRA), new ItemStack(Material.TOTEM_OF_UNDYING, 2),
            new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 8), new ItemStack(Material.COBWEB, 16));
        owner.sendMessage(ChatColor.GREEN + "Комплект CATS выдан. Перезарядка: 5 минут.");
    }
}

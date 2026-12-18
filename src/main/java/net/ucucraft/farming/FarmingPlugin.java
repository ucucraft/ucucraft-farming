package net.ucucraft.farming;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Regional crops. Seeds come from wild grass in a crop's home lands; a crop grows with the temperature
 * Weather gives its spot, fastest at home, slowly in kindred belts and not at all elsewhere (Natural
 * Resources' rule). The look of every seed, stage, harvest and dish lives in UcucraftItems.
 */
public final class FarmingPlugin extends JavaPlugin {
    private final Lang lang = new Lang(this);
    private final Map<String, Crop> crops = new LinkedHashMap<>();
    private final Map<String, Crop> bySeed = new LinkedHashMap<>();
    private Field field;
    private BukkitTask ticker;
    private Growth.Rules rules = new Growth.Rules(0.25, 0, 0.35, 0.15);
    private String namespace = "ucucraft";
    private double catchUpDays = 3, stormChance = 0.25, grassChance = 0.04, boneMeal = 0.2, frostClothDays = 3, homeBonus = 0.3;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        field = new Field(this);
        reload();
        getServer().getPluginManager().registerEvents(field, this);
        getServer().getPluginManager().registerEvents(new FarmListener(this, field), this);
        field.adoptLoaded();
    }

    @Override
    public void onDisable() {
        if (ticker != null) ticker.cancel();
    }

    void reload() {
        reloadConfig();
        var c = getConfig();
        lang.load(c.getString("language", "en"));
        namespace = c.getString("models-namespace", "ucucraft");
        rules = new Growth.Rules(c.getDouble("growth.kindred-speed", 0.25), c.getDouble("growth.foreign-speed", 0),
            c.getDouble("growth.dry-soil", 0.35), c.getDouble("growth.no-water-beside", 0.15));
        catchUpDays = c.getDouble("growth.catch-up-days", 3);
        stormChance = c.getDouble("weather.storm-flatten-chance", 0.25);
        grassChance = c.getDouble("seeds.grass-chance", 0.04);
        boneMeal = c.getDouble("care.bone-meal", 0.2);
        frostClothDays = c.getDouble("care.frost-cloth-days", 3);
        homeBonus = c.getDouble("harvest.home-bonus", 0.3);
        crops.clear();
        bySeed.clear();
        for (Crop crop : Crop.load(c.getConfigurationSection("crops"), getLogger())) {
            crops.put(crop.id(), crop);
            bySeed.put(crop.seed(), crop);
        }
        if (ticker != null) ticker.cancel();
        long period = Math.max(20, c.getLong("growth.update-seconds", 30) * 20);
        ticker = Bukkit.getScheduler().runTaskTimer(this, field::tick, period, period);
    }

    // ------------------------------------------------------------------ shared lookups

    Lang lang() { return lang; }
    Growth.Rules rules() { return rules; }
    String modelNamespace() { return namespace; }
    double catchUpDays() { return catchUpDays; }
    double stormChance() { return stormChance; }
    double grassChance() { return grassChance; }
    double boneMeal() { return boneMeal; }
    double frostClothDays() { return frostClothDays; }
    double homeBonus() { return homeBonus; }
    Crop crop(String id) { return id == null ? null : crops.get(id); }
    Crop cropForSeed(String itemId) { return itemId == null ? null : bySeed.get(itemId); }
    List<Crop> crops() { return List.copyOf(crops.values()); }

    String cropName(Crop crop) {
        String key = "crops." + crop.id();
        String name = lang.raw(key);
        return name.equals(key) ? crop.id() : name;
    }

    /** Home regions, or the belts when it has none, as text for messages. */
    String where(Crop crop) {
        var names = new ArrayList<String>();
        for (String r : crop.regions().isEmpty() ? crop.belts() : crop.regions()) {
            String key = (crop.regions().isEmpty() ? "belts." : "regions.") + r;
            String name = lang.raw(key);
            names.add(name.equals(key) ? r : name);
        }
        names.sort(null);
        return String.join(", ", names);
    }

    String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        var items = Bukkit.getServicesManager().load(net.ucucraft.items.api.ItemsApi.class);
        return items == null ? null : items.id(stack);
    }

    ItemStack item(String id, int amount) {
        var items = Bukkit.getServicesManager().load(net.ucucraft.items.api.ItemsApi.class);
        return items == null ? null : items.create(id, amount);
    }

    // ------------------------------------------------------------------ /farm

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "crops" -> {
                lang.send(sender, "crops.header");
                for (Crop crop : crops.values()) {
                    var t = crop.curve();
                    lang.line(sender, "crops.line", "crop", cropName(crop), "where", where(crop),
                        "from", fmt(t.optimumLow()), "to", fmt(t.optimumHigh()),
                        "kind", lang.raw(crop.perennial() ? "crops.perennial" : "crops.annual"));
                }
            }
            case "info" -> {
                if (!(sender instanceof Player p)) {
                    lang.send(sender, "players-only");
                    return true;
                }
                var target = target(p);
                if (target == null) lang.send(p, "info.none");
                else p.sendMessage(field.status(target));
            }
            case "grow" -> {
                if (!sender.hasPermission("ucucraft.farming.admin.grow")) {
                    lang.send(sender, "no-permission");
                    return true;
                }
                if (!(sender instanceof Player p)) {
                    lang.send(sender, "players-only");
                    return true;
                }
                var target = target(p);
                if (target == null) {
                    lang.send(p, "info.none");
                    return true;
                }
                int stages = args.length > 1 ? parse(args[1]) : 1;
                Crop crop = field.crop(target);
                if (crop != null) field.progress(target, crop, Math.floor(field.progress(target) * 3 + 1e-9) / 3 + stages / 3.0);
                p.sendMessage(field.status(target));
            }
            case "reload" -> {
                if (!sender.hasPermission("ucucraft.farming.admin.reload")) {
                    lang.send(sender, "no-permission");
                    return true;
                }
                reload();
                lang.send(sender, "reloaded", "crops", String.valueOf(crops.size()), "planted", String.valueOf(field.size()));
            }
            default -> {
                lang.send(sender, "help.header");
                for (String line : lang.rawList("help.lines")) sender.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(line));
                if (sender.hasPermission("ucucraft.farming.admin"))
                    for (String line : lang.rawList("help.admin")) sender.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(line));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) return List.of();
        var out = new ArrayList<>(List.of("help", "crops", "info"));
        if (sender.hasPermission("ucucraft.farming.admin.grow")) out.add("grow");
        if (sender.hasPermission("ucucraft.farming.admin.reload")) out.add("reload");
        out.removeIf(s -> !s.startsWith(args[0].toLowerCase(Locale.ROOT)));
        return out;
    }

    /** The crop under the crosshair, or on the farmland block looked at. */
    private Interaction target(Player p) {
        var hit = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(), 5, 0.1, field::ours);
        if (hit != null && hit.getHitEntity() instanceof Interaction i) return i;
        var block = p.getTargetBlockExact(5);
        if (block == null) return null;
        var on = field.at(block.getRelative(org.bukkit.block.BlockFace.UP));
        return on != null ? on : field.at(block);
    }

    private static int parse(String s) {
        try {
            return Math.clamp(Integer.parseInt(s), 1, 3);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }
}

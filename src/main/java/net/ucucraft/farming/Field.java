package net.ucucraft.farming;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * The planted crops. Each is an Interaction entity (the part players click, holding the crop's state)
 * and an ItemDisplay above farmland showing the stage model from the Items pack. Both are saved with the
 * chunk. Loaded crops grow every update; a chunk that loads again catches up on the time it was away.
 */
final class Field implements Listener {
    record Spot(UUID world, int x, int y, int z) {
        static Spot of(Block b) {
            return new Spot(b.getWorld().getUID(), b.getX(), b.getY(), b.getZ());
        }
    }

    private final FarmingPlugin plugin;
    private final Climate climate = new Climate();
    final NamespacedKey cropKey, progressKey, lastKey, coverKey, hurtKey, displayKey;
    private final Map<Spot, UUID> crops = new HashMap<>();

    Field(FarmingPlugin plugin) {
        this.plugin = plugin;
        cropKey = new NamespacedKey(plugin, "crop");
        progressKey = new NamespacedKey(plugin, "progress");
        lastKey = new NamespacedKey(plugin, "last");
        coverKey = new NamespacedKey(plugin, "cover");
        hurtKey = new NamespacedKey(plugin, "hurt");
        displayKey = new NamespacedKey(plugin, "display");
    }

    Climate climate() {
        return climate;
    }

    // ------------------------------------------------------------------ lookup

    Interaction at(Block block) {
        UUID id = crops.get(Spot.of(block));
        return id != null && Bukkit.getEntity(id) instanceof Interaction i && i.isValid() ? i : null;
    }

    boolean ours(Entity e) {
        return e instanceof Interaction && e.getPersistentDataContainer().has(cropKey, PersistentDataType.STRING);
    }

    Crop crop(Interaction e) {
        return plugin.crop(e.getPersistentDataContainer().get(cropKey, PersistentDataType.STRING));
    }

    double progress(Interaction e) {
        return e.getPersistentDataContainer().getOrDefault(progressKey, PersistentDataType.DOUBLE, 0.0);
    }

    Block block(Interaction e) {
        return e.getLocation().getBlock();
    }

    int size() {
        return crops.size();
    }

    // ------------------------------------------------------------------ planting and removal

    Interaction plant(Block block, Crop crop) {
        World world = block.getWorld();
        long now = world.getFullTime();
        var display = world.spawn(block.getLocation().add(0.5, 0.5 - 1 / 16.0, 0.5), ItemDisplay.class, d -> {
            d.setItemStack(model(crop, 0));
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setPersistent(true);
            d.setViewRange(0.6f);
            d.setShadowRadius(0);
            d.getPersistentDataContainer().set(cropKey, PersistentDataType.STRING, crop.id() + ":display");
        });
        var interaction = world.spawn(block.getLocation().add(0.5, 0, 0.5), Interaction.class, i -> {
            i.setInteractionWidth(0.9f);
            i.setInteractionHeight(height(crop, 0));
            i.setResponsive(true);
            i.setPersistent(true);
            var pdc = i.getPersistentDataContainer();
            pdc.set(cropKey, PersistentDataType.STRING, crop.id());
            pdc.set(progressKey, PersistentDataType.DOUBLE, 0.0);
            pdc.set(lastKey, PersistentDataType.LONG, now);
            pdc.set(displayKey, PersistentDataType.STRING, display.getUniqueId().toString());
        });
        crops.put(Spot.of(block), interaction.getUniqueId());
        return interaction;
    }

    void remove(Interaction e) {
        crops.remove(Spot.of(block(e)));
        var display = display(e);
        if (display != null) display.remove();
        e.remove();
    }

    private ItemDisplay display(Interaction e) {
        String id = e.getPersistentDataContainer().get(displayKey, PersistentDataType.STRING);
        if (id == null) return null;
        try {
            return Bukkit.getEntity(UUID.fromString(id)) instanceof ItemDisplay d ? d : null;
        } catch (IllegalArgumentException bad) {
            return null;
        }
    }

    private ItemStack model(Crop crop, int stage) {
        var stack = new ItemStack(Material.PAPER);
        var key = NamespacedKey.fromString(crop.model(plugin.modelNamespace(), stage));
        stack.editMeta(meta -> meta.setItemModel(key));
        return stack;
    }

    private static float height(Crop crop, int stage) {
        return (float) Math.max(0.25, crop.height() * (stage + 1) / 4.0);
    }

    /** Sets progress (clamped to 0..1) and redraws when the stage changes. */
    void progress(Interaction e, Crop crop, double value) {
        double before = progress(e);
        double now = Math.clamp(value, 0, 1);
        e.getPersistentDataContainer().set(progressKey, PersistentDataType.DOUBLE, now);
        int stage = Growth.stage(now);
        if (stage != Growth.stage(before)) redraw(e, crop, stage);
    }

    private void redraw(Interaction e, Crop crop, int stage) {
        e.setInteractionHeight(height(crop, stage));
        var display = display(e);
        if (display != null) display.setItemStack(model(crop, stage));
    }

    // ------------------------------------------------------------------ growth

    /** Brings one crop up to the present: growth for the time since its last update, then frost and storm. */
    void update(Interaction e) {
        Crop crop = crop(e);
        if (crop == null) return;
        var pdc = e.getPersistentDataContainer();
        long now = e.getWorld().getFullTime();
        long last = pdc.getOrDefault(lastKey, PersistentDataType.LONG, now);
        pdc.set(lastKey, PersistentDataType.LONG, now);
        double days = Math.min(plugin.catchUpDays(), Math.max(0, now - last) / 24000.0);
        Block block = block(e);
        var here = climate.at(block);
        var c = conditions(crop, block, here);
        double p = progress(e);
        if (days > 0 && p < 1) p = Math.min(1, p + Growth.gain(crop, Growth.rate(crop, c, plugin.rules()), days));
        long day = Math.floorDiv(now, 24000L);
        boolean exposed = exposed(block);
        boolean covered = pdc.getOrDefault(coverKey, PersistentDataType.LONG, 0L) > now;
        boolean hurtToday = pdc.getOrDefault(hurtKey, PersistentDataType.LONG, Long.MIN_VALUE) == day;
        if (!hurtToday && exposed && !covered && !crop.perennial() && p < 1 && here.celsius() <= crop.frost()) {
            p = p < 1 / 3.0 ? -1 : p - 1 / 3.0;
            pdc.set(hurtKey, PersistentDataType.LONG, day);
            block.getWorld().spawnParticle(Particle.SNOWFLAKE, block.getLocation().add(.5, .5, .5), 12, .3, .3, .3, .01);
        } else if (!hurtToday && exposed && crop.tall() && p >= 1 / 3.0 && here.has("storm")
                && ThreadLocalRandom.current().nextDouble() < plugin.stormChance()) {
            p -= 1 / 3.0;
            pdc.set(hurtKey, PersistentDataType.LONG, day);
            block.getWorld().spawnParticle(Particle.BLOCK, block.getLocation().add(.5, .5, .5), 20, .3, .4, .3,
                Material.SHORT_GRASS.createBlockData());
        }
        if (p < 0) {
            block.getWorld().playSound(block.getLocation(), Sound.BLOCK_GRASS_BREAK, 0.8f, 0.8f);
            remove(e);
            return;
        }
        progress(e, crop, p);
    }

    Growth.Conditions conditions(Crop crop, Block block, Climate.Here here) {
        Block soil = block.getRelative(BlockFace.DOWN);
        boolean exposed = exposed(block);
        boolean watered = soil.getBlockData() instanceof Farmland f && f.getMoisture() >= f.getMaximumMoisture()
            || exposed && here.precipitation() >= 0.25 && !here.has("snow");
        boolean beside = false;
        for (int dx = -1; dx <= 1 && !beside; dx++)
            for (int dz = -1; dz <= 1 && !beside; dz++)
                beside = (dx != 0 || dz != 0) && water(soil.getRelative(dx, 0, dz));
        boolean lit = Math.max(block.getLightFromSky(), block.getLightFromBlocks()) >= 9;
        boolean foggy = here.fog() >= 0.3 || here.has("fog");
        return new Growth.Conditions(here.celsius(), Growth.place(crop, here.region(), here.belt()), lit, watered, beside, foggy);
    }

    private static boolean water(Block b) {
        return b.getType() == Material.WATER || b.getBlockData() instanceof org.bukkit.block.data.Waterlogged w && w.isWaterlogged();
    }

    static boolean exposed(Block block) {
        return block.getY() >= block.getWorld().getHighestBlockYAt(block.getX(), block.getZ());
    }

    /** Every update period: all loaded crops. */
    void tick() {
        // A copy: frost kills a crop inside update, which takes it out of the map.
        for (var entry : java.util.List.copyOf(crops.entrySet())) {
            if (!(Bukkit.getEntity(entry.getValue()) instanceof Interaction e) || !e.isValid()) {
                crops.remove(entry.getKey(), entry.getValue());
                continue;
            }
            update(e);
        }
    }

    @EventHandler
    public void load(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) adopt(e);
    }

    void adopt(Entity e) {
        if (!ours(e)) return;
        var i = (Interaction) e;
        if (crop(i) == null) return;   // a crop removed from config: left alone, not destroyed
        crops.put(Spot.of(block(i)), i.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (i.isValid()) update(i);
        });
    }

    @EventHandler
    public void unload(EntitiesUnloadEvent event) {
        for (Entity e : event.getEntities()) if (ours(e)) crops.remove(Spot.of(block((Interaction) e)));
    }

    void adoptLoaded() {
        for (World world : Bukkit.getWorlds())
            for (Interaction i : world.getEntitiesByClass(Interaction.class)) adopt(i);
    }

    // ------------------------------------------------------------------ reading a crop

    /** The status line for a crop: name, stage, percent and the main thing holding it back. */
    net.kyori.adventure.text.Component status(Interaction e) {
        Crop crop = crop(e);
        Lang lang = plugin.lang();
        if (crop == null) return lang.plain("status.unknown");
        double p = progress(e);
        Block block = block(e);
        var here = climate.at(block);
        var c = conditions(crop, block, here);
        String name = plugin.cropName(crop);
        String temp = String.format(Locale.ROOT, "%.0f", here.celsius());
        String why;
        if (p >= 1) why = lang.raw("status.ripe");
        else if (c.place() == Growth.Place.FOREIGN) why = lang.raw("status.foreign");
        else if (!c.lit()) why = lang.raw("status.dark");
        else if (here.celsius() <= crop.curve().min()) why = lang.raw("status.cold").replace("<min>", fmt(crop.curve().min()));
        else if (here.celsius() >= crop.curve().max()) why = lang.raw("status.hot").replace("<max>", fmt(crop.curve().max()));
        else if (crop.wet() && !c.waterBeside()) why = lang.raw("status.paddy");
        else if (!c.watered()) why = lang.raw("status.dry");
        else if (c.place() == Growth.Place.KINDRED) why = lang.raw("status.kindred");
        else if (here.celsius() < crop.curve().optimumLow()) why = lang.raw("status.cool").replace("<from>", fmt(crop.curve().optimumLow()));
        else if (here.celsius() > crop.curve().optimumHigh()) why = lang.raw("status.warm").replace("<to>", fmt(crop.curve().optimumHigh()));
        else why = lang.raw(c.foggy() && crop.fog() > 1 ? "status.misty" : "status.well");
        boolean covered = e.getPersistentDataContainer().getOrDefault(coverKey, PersistentDataType.LONG, 0L) > e.getWorld().getFullTime();
        return lang.plain("status.line", "crop", name, "stage", String.valueOf(Growth.stage(p) + 1),
                "percent", String.valueOf((int) Math.floor(p * 100)), "temperature", temp)
            .append(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(why))
            .append(covered ? lang.plain("status.covered") : net.kyori.adventure.text.Component.empty());
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }

    void cover(Interaction e, double days) {
        long until = e.getWorld().getFullTime() + (long) (days * 24000);
        e.getPersistentDataContainer().set(coverKey, PersistentDataType.LONG, until);
        e.getWorld().spawnParticle(Particle.WHITE_ASH, e.getLocation().add(0, .6, 0), 30, .4, .3, .4, 0);
    }

    List<Interaction> loaded() {
        return crops.values().stream().map(Bukkit::getEntity).filter(x -> x instanceof Interaction)
            .map(x -> (Interaction) x).toList();
    }
}

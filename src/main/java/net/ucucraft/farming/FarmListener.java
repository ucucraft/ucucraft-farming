package net.ucucraft.farming;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Planting, harvesting, breaking and looking after crops, and keeping their farmland intact. */
final class FarmListener implements Listener {
    private final FarmingPlugin plugin;
    private final Field field;

    FarmListener(FarmingPlugin plugin, Field field) {
        this.plugin = plugin;
        this.field = field;
    }

    // ------------------------------------------------------------------ planting

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void plant(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) return;
        Block soil = event.getClickedBlock();
        if (soil == null || soil.getType() != Material.FARMLAND || event.getBlockFace() != BlockFace.UP) return;
        Player p = event.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        Crop crop = plugin.cropForSeed(plugin.itemId(hand));
        if (crop == null) return;
        event.setCancelled(true);
        Block block = soil.getRelative(BlockFace.UP);
        if (!block.getType().isAir() || field.at(block) != null) return;
        var here = field.climate().at(block);
        var place = Growth.place(crop, here.region(), here.belt());
        if (place == Growth.Place.FOREIGN && plugin.rules().foreign() <= 0) {
            ActionBars.send(plugin, p, plugin.lang().plain("plant.foreign", "crop", plugin.cropName(crop), "where", plugin.where(crop)));
            return;
        }
        // Claims and other protection see an ordinary block placement.
        var check = new BlockPlaceEvent(block, block.getState(), soil, hand, p, true, EquipmentSlot.HAND);
        plugin.getServer().getPluginManager().callEvent(check);
        if (check.isCancelled()) return;
        field.plant(block, crop);
        if (p.getGameMode() != GameMode.CREATIVE) hand.subtract();
        block.getWorld().playSound(block.getLocation(), Sound.ITEM_CROP_PLANT, 1f, 1f);
        if (place == Growth.Place.KINDRED)
            ActionBars.send(plugin, p, plugin.lang().plain("plant.kindred", "crop", plugin.cropName(crop), "where", plugin.where(crop)));
        else if (crop.wet() && !field.conditions(crop, block, here).waterBeside())
            ActionBars.send(plugin, p, plugin.lang().plain("plant.paddy", "crop", plugin.cropName(crop)));
    }

    // ------------------------------------------------------------------ harvesting and care

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void use(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Interaction e) || !field.ours(e)) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player p = event.getPlayer();
        Crop crop = field.crop(e);
        if (crop == null) return;
        if (!allowed(p, field.block(e))) return;
        field.update(e);
        if (!e.isValid()) return;
        ItemStack hand = p.getInventory().getItemInMainHand();
        String held = plugin.itemId(hand);
        double progress = field.progress(e);
        if ("frost_cloth".equals(held)) {
            field.cover(e, plugin.frostClothDays());
            if (p.getGameMode() != GameMode.CREATIVE) hand.subtract();
            ActionBars.send(plugin, p, plugin.lang().plain("care.covered", "crop", plugin.cropName(crop),
                "days", String.valueOf((int) plugin.frostClothDays())));
            return;
        }
        if (hand.getType() == Material.BONE_MEAL && held == null && progress < 1) {
            var here = field.climate().at(field.block(e));
            var place = Growth.place(crop, here.region(), here.belt());
            double boost = plugin.boneMeal() * switch (place) {
                case HOME, ANYWHERE -> 1;
                case KINDRED -> plugin.rules().kindred();
                case FOREIGN -> plugin.rules().foreign();
            };
            if (p.getGameMode() != GameMode.CREATIVE) hand.subtract();
            e.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, e.getLocation().add(0, .5, 0), 10, .3, .3, .3, 0);
            e.getWorld().playSound(e.getLocation(), Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
            if (boost > 0) field.progress(e, crop, progress + boost);
            return;
        }
        if (progress >= 1) {
            harvest(p, e, crop);
            return;
        }
        ActionBars.send(plugin, p, field.status(e));
    }

    private void harvest(Player p, Interaction e, Crop crop) {
        var at = e.getLocation().add(0, 0.5, 0);
        var random = ThreadLocalRandom.current();
        int amount = crop.yield()[0] + (crop.yield()[1] > crop.yield()[0] ? random.nextInt(crop.yield()[1] - crop.yield()[0] + 1) : 0);
        var here = field.climate().at(field.block(e));
        if (Growth.place(crop, here.region(), here.belt()) == Growth.Place.HOME && random.nextDouble() < plugin.homeBonus()) amount++;
        var event = new net.ucucraft.items.api.CropHarvestEvent(p, crop.id(), amount);
        plugin.getServer().getPluginManager().callEvent(event);
        drop(at, crop.produce(), event.getAmount());
        e.getWorld().playSound(at, Sound.BLOCK_CROP_BREAK, 1f, 1f);
        if (crop.perennial()) {
            field.progress(e, crop, Growth.REGROW);
            return;
        }
        int seeds = 0;
        for (int i = 0; i < 2; i++) if (random.nextDouble() < crop.seedBack()) seeds++;
        drop(at, crop.seed(), Math.max(1, seeds));
        field.remove(e);
    }

    private void drop(org.bukkit.Location at, String id, int amount) {
        if (amount <= 0) return;
        var stack = plugin.item(id, amount);
        if (stack != null) at.getWorld().dropItemNaturally(at, stack);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void hit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Interaction e) || !field.ours(e)) return;
        event.setCancelled(true);
        if (!(event.getDamager() instanceof Player p)) return;
        Crop crop = field.crop(e);
        if (crop == null || !allowed(p, field.block(e))) return;
        field.update(e);
        if (!e.isValid()) return;
        if (field.progress(e) >= 1 && !crop.perennial()) {
            harvest(p, e, crop);
            return;
        }
        if (field.progress(e) >= 1) drop(e.getLocation().add(0, .5, 0), crop.produce(), crop.yield()[0]);
        if (p.getGameMode() != GameMode.CREATIVE) drop(e.getLocation().add(0, .5, 0), crop.seed(), 1);
        e.getWorld().playSound(e.getLocation(), Sound.BLOCK_CROP_BREAK, 1f, 1f);
        field.remove(e);
    }

    /** Claims and other protection: a crop counts as a block at its spot. */
    private boolean allowed(Player p, Block block) {
        var check = new BlockBreakEvent(block, p);
        check.setDropItems(false);
        plugin.getServer().getPluginManager().callEvent(check);
        return !check.isCancelled();
    }

    // ------------------------------------------------------------------ seeds from the wild

    /** Plants that may hold a wild seed. The dry ones are most of what grows in the deserts. */
    private static final java.util.Set<Material> WILD = java.util.Set.of(Material.SHORT_GRASS, Material.TALL_GRASS,
        Material.FERN, Material.LARGE_FERN, Material.SHORT_DRY_GRASS, Material.TALL_DRY_GRASS, Material.DEAD_BUSH);

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void grass(BlockBreakEvent event) {
        Material m = event.getBlock().getType();
        if (!WILD.contains(m)) return;
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        var random = ThreadLocalRandom.current();
        if (random.nextDouble() >= plugin.grassChance()) return;
        var here = field.climate().at(event.getBlock());
        List<Crop> home = new ArrayList<>(), kindred = new ArrayList<>();
        for (Crop crop : plugin.crops()) {
            switch (Growth.place(crop, here.region(), here.belt())) {
                case HOME, ANYWHERE -> home.add(crop);
                case KINDRED -> kindred.add(crop);
                default -> { }
            }
        }
        List<Crop> pool = !home.isEmpty() ? home : random.nextDouble() < plugin.rules().kindred() ? kindred : List.of();
        if (pool.isEmpty()) return;
        drop(event.getBlock().getLocation().add(.5, .3, .5), pool.get(random.nextInt(pool.size())).seed(), 1);
    }

    // ------------------------------------------------------------------ keeping the field

    private boolean underCrop(Block soil) {
        return soil.getType() == Material.FARMLAND && field.at(soil.getRelative(BlockFace.UP)) != null;
    }

    @EventHandler(ignoreCancelled = true)
    public void trample(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL && event.getClickedBlock() != null && underCrop(event.getClickedBlock()))
            event.setUseInteractedBlock(Event.Result.DENY);
    }

    @EventHandler(ignoreCancelled = true)
    public void trample(EntityInteractEvent event) {
        if (underCrop(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void dry(BlockFadeEvent event) {
        if (underCrop(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void occupy(BlockPlaceEvent event) {
        if (field.at(event.getBlockPlaced()) != null) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void flood(BlockFromToEvent event) {
        if (field.at(event.getToBlock()) != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dig(BlockBreakEvent event) {
        pop(event.getBlock().getRelative(BlockFace.UP));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void blast(EntityExplodeEvent event) {
        for (Block b : event.blockList()) pop(b.getRelative(BlockFace.UP));
    }

    /** The soil under a crop is gone: the plant drops its seed. */
    private void pop(Block block) {
        var e = field.at(block);
        if (e == null) return;
        Crop crop = field.crop(e);
        if (crop != null) drop(e.getLocation().add(0, .3, 0), field.progress(e) >= 1 ? crop.produce() : crop.seed(), 1);
        field.remove(e);
    }
}

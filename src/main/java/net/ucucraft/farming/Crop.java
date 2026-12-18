package net.ucucraft.farming;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * One crop from config.yml. Temperatures are °C at the plant, as Weather computes them.
 *
 * @param days      in-game days from planting to ripe in ideal conditions (perennials regrow in a third of it)
 * @param curve     no growth at or below min and at or above max, full growth between the two optimum values
 * @param frost     at or below this the plant is hurt on an exposed night (ripe and perennial plants only stall)
 * @param regions   home regions: full speed; empty means every land in its belts is home
 * @param belts     kindred belts: outside home, still grows at the kindred speed
 * @param wet       needs water beside its farmland (rice paddies, cranberry bogs)
 * @param tall      a storm can flatten it
 * @param fog       growth multiplier in fog (tea likes mist)
 * @param height    interaction height when ripe, in blocks
 */
public record Crop(String id, String seed, String produce, int[] yield, double seedBack, double days,
                   Growth.Curve curve, double frost, Set<String> regions, Set<String> belts,
                   boolean perennial, boolean wet, boolean tall, double fog, double height) {

    public String model(String namespace, int stage) {
        return namespace + ":crop_" + id + "_" + stage;
    }

    static List<Crop> load(ConfigurationSection section, java.util.logging.Logger log) {
        var out = new ArrayList<Crop>();
        if (section == null) return out;
        for (String id : section.getKeys(false)) {
            var c = section.getConfigurationSection(id);
            if (c == null || !c.getBoolean("enabled", true)) continue;
            var t = c.getDoubleList("temperature");
            if (t.size() != 4) {
                log.warning("Crop " + id + ": temperature needs four values [min, optimum low, optimum high, max].");
                continue;
            }
            var y = c.getIntegerList("yield");
            out.add(new Crop(id, c.getString("seed", id + "_seeds"), c.getString("produce", id),
                new int[]{y.isEmpty() ? 1 : y.get(0), y.size() < 2 ? (y.isEmpty() ? 1 : y.get(0)) : y.get(1)},
                c.getDouble("seed-back", 0.5), Math.max(0.1, c.getDouble("days", 5)),
                new Growth.Curve(t.get(0), t.get(1), t.get(2), t.get(3)), c.getDouble("frost", -1),
                lower(c.getStringList("regions")), lower(c.getStringList("belts")),
                c.getBoolean("perennial", false), c.getBoolean("wet", false), c.getBoolean("tall", false),
                c.getDouble("fog", 1), c.getDouble("height", 0.9)));
        }
        return out;
    }

    private static Set<String> lower(List<String> values) {
        return Set.copyOf(values.stream().map(v -> v.toLowerCase(Locale.ROOT)).toList());
    }
}

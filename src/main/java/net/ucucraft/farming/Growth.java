package net.ucucraft.farming;

/** The growth arithmetic, free of server types so it can be tested. */
public final class Growth {
    private Growth() {}

    /** Where a crop stands, by the Natural Resources rule. */
    public enum Place { HOME, KINDRED, FOREIGN, ANYWHERE }

    public record Curve(double min, double optimumLow, double optimumHigh, double max) {
        /** 0 at or beyond the limits, 1 across the optimum, linear in between. */
        public double factor(double celsius) {
            if (Double.isNaN(celsius) || celsius <= min || celsius >= max) return 0;
            if (celsius < optimumLow) return (celsius - min) / (optimumLow - min);
            if (celsius > optimumHigh) return (max - celsius) / (max - optimumHigh);
            return 1;
        }
    }

    /** The conditions at one plant. */
    public record Conditions(double celsius, Place place, boolean lit, boolean watered, boolean waterBeside, boolean foggy) {}

    /** Settings shared by every crop. */
    public record Rules(double kindred, double foreign, double dry, double noWaterBeside) {}

    public static Place place(Crop crop, String region, String belt) {
        if (belt == null) return Place.ANYWHERE;
        if (region != null && crop.regions().contains(region)) return Place.HOME;
        if (crop.regions().isEmpty() && crop.belts().contains(belt)) return Place.HOME;
        if (crop.belts().contains(belt)) return Place.KINDRED;
        return Place.FOREIGN;
    }

    /** Growth speed multiplier, 0 to about 1.35. */
    public static double rate(Crop crop, Conditions c, Rules rules) {
        if (!c.lit()) return 0;
        double place = switch (c.place()) {
            case HOME, ANYWHERE -> 1;
            case KINDRED -> rules.kindred();
            case FOREIGN -> rules.foreign();
        };
        double water = c.watered() ? 1 : rules.dry();
        if (crop.wet() && !c.waterBeside()) water *= rules.noWaterBeside();
        double fog = c.foggy() ? crop.fog() : 1;
        return crop.curve().factor(c.celsius()) * place * water * fog;
    }

    /** Progress gained in `days` in-game days at this rate. Progress 1 is ripe. */
    public static double gain(Crop crop, double rate, double days) {
        return Math.max(0, rate) * days / crop.days();
    }

    /** Stage 0 to 3 from progress 0 to 1. */
    public static int stage(double progress) {
        return progress >= 1 ? 3 : Math.clamp((int) (progress * 3), 0, 2);
    }

    /** Where a perennial goes back to after harvest: the start of its fruiting stage. */
    public static final double REGROW = 2.0 / 3.0;
}

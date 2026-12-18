package net.ucucraft.farming;

import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;

/**
 * Reads the place a crop grows in: temperature and weather from UcucraftWeather, region and belt from
 * UcucraftNaturalResources. Each is optional. Without Weather the biome's vanilla temperature stands in;
 * without Natural Resources every crop is at home everywhere.
 */
final class Climate {
    record Here(double celsius, String region, String belt, Set<String> conditions, double fog, double precipitation) {
        boolean has(String condition) {
            return conditions.contains(condition);
        }
    }

    Here at(Block block) {
        Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        double celsius = Double.NaN;
        Set<String> conditions = Set.of();
        double fog = 0, rain = 0;
        if (Bukkit.getPluginManager().isPluginEnabled("UcucraftWeather")) {
            try {
                var weather = Bukkit.getServicesManager().load(net.ucucraft.weather.api.WeatherApi.class);
                if (weather != null) {
                    celsius = weather.temperature(loc);
                    var local = weather.weather(loc);
                    if (local != null) {
                        conditions = local.conditions();
                        fog = local.fog();
                        rain = local.precipitation();
                    }
                }
            } catch (NoClassDefFoundError ignored) {
                // Weather went away.
            }
        }
        if (Double.isNaN(celsius)) celsius = vanilla(block);
        String region = null, belt = null;
        if (Bukkit.getPluginManager().isPluginEnabled("UcucraftNaturalResources")) {
            try {
                var map = Bukkit.getServicesManager().load(net.ucucraft.naturalresources.api.ClimateMap.class);
                var column = map == null ? null : map.column(block.getWorld(), block.getX(), block.getZ());
                if (column != null) {
                    region = column.region();
                    belt = column.belt();
                }
            } catch (NoClassDefFoundError ignored) {
                // Natural Resources went away.
            }
        }
        return new Here(celsius, region, belt, conditions, fog, rain);
    }

    /** Vanilla biome temperature (plains 0.8, desert 2.0, snowy plains 0.0) as rough °C. */
    static double vanilla(Block block) {
        return block.getTemperature() * 25 - 2;
    }
}

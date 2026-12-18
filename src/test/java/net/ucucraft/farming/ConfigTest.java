package net.ucucraft.farming;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigTest {
    static final Path RES = Path.of("src/main/resources");

    @Test void twelveCropsLoad() {
        var config = YamlConfiguration.loadConfiguration(RES.resolve("config.yml").toFile());
        var crops = Crop.load(config.getConfigurationSection("crops"), Logger.getLogger("test"));
        assertEquals(12, crops.size());
        for (Crop c : crops) {
            assertTrue(c.curve().min() < c.curve().optimumLow() && c.curve().optimumLow() <= c.curve().optimumHigh()
                && c.curve().optimumHigh() < c.curve().max(), c.id());
            assertFalse(c.belts().isEmpty(), c.id());
            assertTrue(c.frost() < c.curve().optimumLow(), c.id());
        }
    }

    @Test void languagesHaveTheSameKeys() {
        var en = YamlConfiguration.loadConfiguration(RES.resolve("lang/en.yml").toFile());
        var uk = YamlConfiguration.loadConfiguration(RES.resolve("lang/uk.yml").toFile());
        assertEquals(en.getKeys(true), uk.getKeys(true));
        var config = YamlConfiguration.loadConfiguration(RES.resolve("config.yml").toFile());
        for (Crop c : Crop.load(config.getConfigurationSection("crops"), Logger.getLogger("test"))) {
            assertTrue(en.isString("crops." + c.id()), "name of " + c.id());
            for (String r : c.regions()) assertTrue(en.isString("regions." + r), "region " + r);
            for (String b : c.belts()) assertTrue(en.isString("belts." + b), "belt " + b);
        }
    }

    /** Every seed, harvest and stage model must exist in UcucraftItems (when the sibling repo is here). */
    @Test void itemsDefineEverything() throws Exception {
        File items = new File("../ucucraft-items/src/main/resources/config.yml");
        File files = new File("../ucucraft-items/src/main/resources/pack/files.txt");
        if (!items.isFile() || !files.isFile()) return;
        ConfigurationSection defined = YamlConfiguration.loadConfiguration(items).getConfigurationSection("items");
        Set<String> pack = new HashSet<>(Files.readAllLines(files.toPath()));
        var config = YamlConfiguration.loadConfiguration(RES.resolve("config.yml").toFile());
        for (Crop c : Crop.load(config.getConfigurationSection("crops"), Logger.getLogger("test"))) {
            assertTrue(defined.contains(c.seed()), c.seed());
            assertTrue(defined.contains(c.produce()), c.produce());
            for (int stage = 0; stage < 4; stage++)
                assertTrue(pack.contains("assets/ucucraft/items/crop_" + c.id() + "_" + stage + ".json"), c.id() + " stage " + stage);
        }
        assertTrue(defined.contains("frost_cloth"));
    }
}

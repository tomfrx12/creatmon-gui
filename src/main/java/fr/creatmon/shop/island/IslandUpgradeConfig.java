package fr.creatmon.shop.island;

import com.google.gson.*;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class IslandUpgradeConfig {

    public record UpgradeDef(String id, String name, String icon, int maxLevel, int[] costs) {
        /** Coût pour passer du niveau {@code level} au niveau {@code level+1}. */
        public int costFor(int level) {
            if (level < 0 || level >= costs.length) return Integer.MAX_VALUE;
            return costs[level];
        }
    }

    private static List<UpgradeDef> UPGRADES = defaults();

    /** Chargé au démarrage du serveur depuis {@code config/creatmon_gui_upgrades.json}. */
    public static void load() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("creatmon_gui_upgrades.json");
        if (!Files.exists(file)) writeDefaults(file);
        try (var reader = Files.newBufferedReader(file)) {
            JsonArray arr = JsonParser.parseReader(reader)
                .getAsJsonObject().getAsJsonArray("upgrades");
            List<UpgradeDef> list = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                JsonArray costsArr = o.getAsJsonArray("costs");
                int[] costs = new int[costsArr.size()];
                for (int i = 0; i < costs.length; i++) costs[i] = costsArr.get(i).getAsInt();
                list.add(new UpgradeDef(
                    o.get("id").getAsString(),
                    o.get("name").getAsString(),
                    o.get("icon").getAsString(),
                    o.get("maxLevel").getAsInt(),
                    costs
                ));
            }
            UPGRADES = list;
        } catch (Exception e) {
            UPGRADES = defaults();
        }
    }

    public static List<UpgradeDef> get() { return UPGRADES; }

    private static void writeDefaults(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            JsonObject root = new JsonObject();
            JsonArray arr = new JsonArray();
            for (UpgradeDef d : defaults()) {
                JsonObject o = new JsonObject();
                o.addProperty("id",       d.id());
                o.addProperty("name",     d.name());
                o.addProperty("icon",     d.icon());
                o.addProperty("maxLevel", d.maxLevel());
                JsonArray costs = new JsonArray();
                for (int c : d.costs()) costs.add(c);
                o.add("costs", costs);
                arr.add(o);
            }
            root.add("upgrades", arr);
            Files.writeString(file, gson.toJson(root));
        } catch (IOException ignored) {}
    }

    private static List<UpgradeDef> defaults() {
        return List.of(
            new UpgradeDef("size",    "Taille de l'île",   "minecraft:grass_block",       5,  new int[]{ 5000, 10000, 20000, 40000,  80000 }),
            new UpgradeDef("members", "Slots membres",      "minecraft:player_head",       5,  new int[]{ 3000,  6000, 12000, 25000,  50000 }),
            new UpgradeDef("gen",     "Générateur",         "minecraft:furnace",           10, new int[]{ 2000,  4000,  8000, 15000,  25000,
                                                                                                          40000, 60000, 80000,100000, 150000 }),
            new UpgradeDef("chests",  "Capacité coffres",   "minecraft:chest",             5,  new int[]{ 1500,  3000,  6000, 12000,  25000 }),
            new UpgradeDef("speed",   "Vitesse croissance", "minecraft:bone_meal",         5,  new int[]{ 2500,  5000, 10000, 20000,  40000 }),
            new UpgradeDef("mobs",    "Limite de mobs",     "minecraft:creeper_spawn_egg", 5,  new int[]{ 2000,  4000,  8000, 16000,  32000 })
        );
    }
}

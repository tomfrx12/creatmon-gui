package fr.creatmon.shop.island;

import com.google.gson.*;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class IslandUpgradeConfig {

    public record UpgradeDef(String id, String name, String icon, int maxLevel, int[] costs, int[] sizes) {
        /** Coût pour passer du niveau {@code level} au niveau {@code level+1}. */
        public int costFor(int level) {
            int idx = level - 1;
            if (idx < 0 || idx >= costs.length) return Integer.MAX_VALUE;
            return costs[idx];
        }
        /** Taille au niveau {@code level}, ou 0 si non défini. */
        public int sizeAt(int level) {
            int idx = level - 1;
            if (sizes == null || idx < 0 || idx >= sizes.length) return 0;
            return sizes[idx];
        }
    }

    private static List<UpgradeDef> UPGRADES = List.of();

    /** Chargé au démarrage du serveur depuis {@code config/creatmon_gui_upgrades.json}. */
    public static void load() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("creatmon_gui_upgrades.json");
        if (!Files.exists(file)) return;
        try (var reader = Files.newBufferedReader(file)) {
            JsonArray arr = JsonParser.parseReader(reader)
                .getAsJsonObject().getAsJsonArray("upgrades");
            List<UpgradeDef> list = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                JsonArray costsArr = o.getAsJsonArray("costs");
                int[] costs = new int[costsArr.size()];
                for (int i = 0; i < costs.length; i++) costs[i] = costsArr.get(i).getAsInt();
                int[] sizes = new int[0];
                if (o.has("sizes")) {
                    JsonArray sizesArr = o.getAsJsonArray("sizes");
                    sizes = new int[sizesArr.size()];
                    for (int i = 0; i < sizes.length; i++) sizes[i] = sizesArr.get(i).getAsInt();
                }
                list.add(new UpgradeDef(
                    o.get("id").getAsString(),
                    o.get("name").getAsString(),
                    o.get("icon").getAsString(),
                    o.get("maxLevel").getAsInt(),
                    costs,
                    sizes
                ));
            }
            UPGRADES = list;
        } catch (Exception ignored) {}
    }

    public static List<UpgradeDef> get() { return UPGRADES; }
}

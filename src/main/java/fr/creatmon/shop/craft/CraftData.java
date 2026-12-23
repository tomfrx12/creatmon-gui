package fr.creatmon.shop.craft;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

public class CraftData {

    private static final Logger LOGGER      = LoggerFactory.getLogger("creatmon_craft");
    public  static final long   DURATION_MS = 24L * 60 * 60 * 1000;
    private static final String FILE        = "creatmon_craft.json";
    private static final String POOLS_FILE  = "creatmon_craft_pools.json";
    private static final Gson   GSON        = new GsonBuilder().setPrettyPrinting().create();

    // ── Pools par défaut ──────────────────────────────────────────────
    // Chargés depuis config/creatmon_craft_pools.json au démarrage.
    // Le fichier est créé automatiquement s'il n'existe pas.

    private static final Map<CraftTarget.Difficulty, String[]> DEFAULT_POOLS = new EnumMap<>(CraftTarget.Difficulty.class);
    static {
        DEFAULT_POOLS.put(CraftTarget.Difficulty.SIMPLE, new String[]{
            "create:andesite_alloy",
            "create:copper_sheet",
            "create:iron_sheet",
            "create:golden_sheet",
            "create:zinc_ingot",
            "create:shaft",
            "create:cogwheel",
            "create:andesite_funnel",
            "create:andesite_tunnel",
            "create:rose_quartz",
            "cobblemon:poke_ball",
            "cobblemon:heal_ball",
            "cobblemon:premier_ball",
        });
        DEFAULT_POOLS.put(CraftTarget.Difficulty.MODERE, new String[]{
            "create:brass_ingot",
            "create:brass_sheet",
            "create:sturdy_sheet",
            "create:large_cogwheel",
            "create:mechanical_bearing",
            "create:turntable",
            "create:mechanical_piston",
            "create:windmill_bearing",
            "create:brass_funnel",
            "create:brass_tunnel",
            "create:spout",
            "create:deployer",
            "create:large_water_wheel",
            "cobblemon:great_ball",
            "cobblemon:net_ball",
            "cobblemon:nest_ball",
            "cobblemon:repeat_ball",
        });
        DEFAULT_POOLS.put(CraftTarget.Difficulty.COMPLEXE, new String[]{
            "create:flywheel",
            "create:crushing_wheel",
            "create:mechanical_pump",
            "create:mechanical_drill",
            "create:mechanical_press",
            "create:mechanical_mixer",
            "create:encased_fan",
            "create:item_vault",
            "create:fluid_tank",
            "create:steam_engine",
            "create:mechanical_saw",
            "create:mechanical_arm",
            "cobblemon:ultra_ball",
            "cobblemon:dusk_ball",
            "cobblemon:timer_ball",
            "cobblemon:luxury_ball",
        });
        DEFAULT_POOLS.put(CraftTarget.Difficulty.EXPERT, new String[]{
            "create:precision_mechanism",
            "create:sequenced_gearshift",
            "create:rotation_speed_controller",
            "create:mechanical_crafter",
            "create:smart_fluid_pipe",
            "create:chromatic_compound",
            "create:refined_radiance",
            "cobblemon:beast_ball",
        });
    }

    private static Map<CraftTarget.Difficulty, List<String>> loadedPools = new EnumMap<>(CraftTarget.Difficulty.class);

    private static final Random RNG = new Random();

    // ── State ─────────────────────────────────────────────────────────

    public static List<CraftTarget>          currentTargets = new ArrayList<>();
    public static long                        nextResetAt    = 0;
    public static Map<UUID, Set<String>>      completions    = new HashMap<>();

    // ── Chargement des pools ──────────────────────────────────────────

    public static void loadPools() {
        Path p = FMLPaths.CONFIGDIR.get().resolve(POOLS_FILE);
        if (!Files.exists(p)) {
            writePools(p, DEFAULT_POOLS);
            LOGGER.info("[Atelier] {} créé avec les pools par défaut.", POOLS_FILE);
        }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            loadedPools.clear();
            for (CraftTarget.Difficulty diff : CraftTarget.Difficulty.values()) {
                String key = diff.name();
                if (!root.has(key)) {
                    LOGGER.warn("[Atelier] Pool '{}' absente dans {}, utilisation des valeurs par défaut.", key, POOLS_FILE);
                    loadedPools.put(diff, new ArrayList<>(Arrays.asList(DEFAULT_POOLS.get(diff))));
                    continue;
                }
                List<String> items = new ArrayList<>();
                for (JsonElement e : root.getAsJsonArray(key)) items.add(e.getAsString());
                loadedPools.put(diff, items);
            }
            LOGGER.info("[Atelier] Pools chargées depuis {}.", POOLS_FILE);
        } catch (Exception ex) {
            LOGGER.error("[Atelier] Erreur lecture des pools, utilisation des valeurs par défaut: {}", ex.getMessage());
            for (var e : DEFAULT_POOLS.entrySet())
                loadedPools.put(e.getKey(), new ArrayList<>(Arrays.asList(e.getValue())));
        }
    }

    private static void writePools(Path p, Map<CraftTarget.Difficulty, String[]> pools) {
        try {
            Files.createDirectories(p.getParent());
            JsonObject root = new JsonObject();
            for (CraftTarget.Difficulty diff : CraftTarget.Difficulty.values()) {
                JsonArray arr = new JsonArray();
                for (String item : pools.get(diff)) arr.add(item);
                root.add(diff.name(), arr);
            }
            try (Writer w = Files.newBufferedWriter(p)) { GSON.toJson(root, w); }
        } catch (Exception ex) {
            LOGGER.error("[Atelier] Impossible d'écrire {}: {}", POOLS_FILE, ex.getMessage());
        }
    }

    // ── Generation ────────────────────────────────────────────────────

    public static void generateNew() {
        currentTargets.clear();
        completions.clear();
        nextResetAt = System.currentTimeMillis() + DURATION_MS;

        if (loadedPools.isEmpty()) loadPools();

        Map<CraftTarget.Difficulty, List<String>> pools = new EnumMap<>(CraftTarget.Difficulty.class);
        for (var e : loadedPools.entrySet()) pools.put(e.getKey(), shuffled(e.getValue()));
        Map<CraftTarget.Difficulty, Integer> cursors = new EnumMap<>(CraftTarget.Difficulty.class);

        int generated = 0, attempts = 0;
        while (generated < 6 && attempts < 200) {
            attempts++;
            CraftTarget.Difficulty diff = randomDifficulty();
            List<String> pool = pools.get(diff);
            int cursor = cursors.getOrDefault(diff, 0);
            if (cursor >= pool.size()) continue;
            String itemId = pool.get(cursor);
            cursors.put(diff, cursor + 1);
            if (!itemExistsInRegistry(itemId)) {
                LOGGER.warn("[Atelier] Item absent du registry, ignoré: {}", itemId);
                continue;
            }
            currentTargets.add(new CraftTarget(itemId, diff.defaultQty, diff));
            generated++;
        }

        save();
        LOGGER.info("[Atelier] Nouveaux objectifs générés: {}", currentTargets.stream()
            .map(t -> t.itemId() + "×" + t.quantity() + "(" + t.difficulty().label + ")")
            .collect(Collectors.joining(", ")));
    }

    private static boolean itemExistsInRegistry(String itemId) {
        var rl = ResourceLocation.tryParse(itemId);
        if (rl == null) return false;
        var key = ResourceKey.create(Registries.ITEM, rl);
        return BuiltInRegistries.ITEM.getHolder(key).isPresent();
    }

    private static List<String> shuffled(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        Collections.shuffle(copy, RNG);
        return copy;
    }

    /** Poids : SIMPLE 40%, MODERE 30%, COMPLEXE 20%, EXPERT 10% */
    private static CraftTarget.Difficulty randomDifficulty() {
        int roll = RNG.nextInt(100);
        if (roll < 40) return CraftTarget.Difficulty.SIMPLE;
        if (roll < 70) return CraftTarget.Difficulty.MODERE;
        if (roll < 90) return CraftTarget.Difficulty.COMPLEXE;
        return CraftTarget.Difficulty.EXPERT;
    }

    // ── Completion ────────────────────────────────────────────────────

    /** Returns reward if newly completed, 0 otherwise. */
    public static int tryComplete(UUID playerUUID, String itemId) {
        for (CraftTarget target : currentTargets) {
            if (target.itemId().equals(itemId)) {
                Set<String> done = completions.computeIfAbsent(playerUUID, k -> new HashSet<>());
                if (done.add(target.itemId())) {
                    save();
                    return target.difficulty().reward;
                }
                return 0;
            }
        }
        return 0;
    }

    public static Set<String> getCompletions(UUID uuid) {
        return completions.getOrDefault(uuid, Collections.emptySet());
    }

    public static boolean isExpired() {
        return System.currentTimeMillis() >= nextResetAt;
    }

    public static long timeRemainingMs() {
        return Math.max(0, nextResetAt - System.currentTimeMillis());
    }

    // ── Persistence ───────────────────────────────────────────────────

    public static void load() {
        loadPools();
        Path p = FMLPaths.CONFIGDIR.get().resolve(FILE);
        if (!Files.exists(p)) { generateNew(); return; }
        try (Reader r = Files.newBufferedReader(p)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            nextResetAt = root.get("nextResetAt").getAsLong();
            currentTargets.clear();
            for (JsonElement e : root.getAsJsonArray("targets")) {
                JsonObject o = e.getAsJsonObject();
                currentTargets.add(new CraftTarget(
                    o.get("itemId").getAsString(),
                    o.get("quantity").getAsInt(),
                    CraftTarget.Difficulty.valueOf(o.get("difficulty").getAsString())));
            }
            completions.clear();
            if (root.has("completions")) {
                for (var entry : root.getAsJsonObject("completions").entrySet()) {
                    Set<String> set = new HashSet<>();
                    for (JsonElement e : entry.getValue().getAsJsonArray()) set.add(e.getAsString());
                    completions.put(UUID.fromString(entry.getKey()), set);
                }
            }
            if (isExpired()) generateNew();
        } catch (Exception ex) {
            LOGGER.error("[Atelier] Erreur chargement: {}", ex.getMessage());
            generateNew();
        }
    }

    public static void save() {
        Path p = FMLPaths.CONFIGDIR.get().resolve(FILE);
        try {
            Files.createDirectories(p.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("nextResetAt", nextResetAt);
            JsonArray targets = new JsonArray();
            for (CraftTarget t : currentTargets) {
                JsonObject o = new JsonObject();
                o.addProperty("itemId",     t.itemId());
                o.addProperty("quantity",   t.quantity());
                o.addProperty("difficulty", t.difficulty().name());
                targets.add(o);
            }
            root.add("targets", targets);
            JsonObject comps = new JsonObject();
            completions.forEach((uuid, set) -> {
                JsonArray arr = new JsonArray();
                set.forEach(arr::add);
                comps.add(uuid.toString(), arr);
            });
            root.add("completions", comps);
            try (Writer w = Files.newBufferedWriter(p)) { GSON.toJson(root, w); }
        } catch (Exception ex) {
            LOGGER.error("[Atelier] Erreur sauvegarde: {}", ex.getMessage());
        }
    }
}

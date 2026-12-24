package fr.creatmon.shop.legendary;

import com.google.gson.*;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class LegendarySpawnConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("creatmon_legendary");
    private static final String FILE   = "creatmon_legendary.json";
    private static final Gson   GSON   = new GsonBuilder().setPrettyPrinting().create();

    // ── Champs ────────────────────────────────────────────────────────
    public boolean      enabled                  = true;
    public String       timezone                 = "Europe/Paris";
    public String       resourceDimension        = "minecraft:overworld";
    public List<String> excludedDimensions       = new ArrayList<>(List.of("kubejs:spawn", "kubejs:islands"));
    public double       spawnChancePercent       = 3.0;
    public int          maxSpawnsPerHour         = 0;        // 0 = illimité
    public int          cooldownMinutesPerPlayer = 120;
    public int          afkThresholdMinutes      = 10;       // 0 = désactivé
    public LevelRange   pokemonLevel             = new LevelRange(50, 70);
    public Announce     announcement             = new Announce();
    public String       spawnSound               = "minecraft:entity.lightning_bolt.thunder";
    public List<BiomeEntry> biomeMapping         = new ArrayList<>();
    public List<PoolEntry>  fallbackPool         = new ArrayList<>();

    // ── Sous-classes ─────────────────────────────────────────────────

    public static class LevelRange {
        public int min = 50, max = 70;
        public LevelRange() {}
        public LevelRange(int min, int max) { this.min = min; this.max = max; }
        public int random(Random rng) {
            return (min >= max) ? min : min + rng.nextInt(max - min + 1);
        }
    }

    public static class Announce {
        // "global" | "resource_dim" | "player_only" | "none"
        public String mode          = "global";
        public String globalMessage = "§6✦ §eUn §6{pokemon} §elégendaire est apparu près de §f{player} §e(§7{biome}§e) !";
        public String playerMessage = "§6✦ §eUn §6{pokemon} §elégendaire est apparu près de toi !";
    }

    public static class BiomeEntry {
        // Exact ID ("minecraft:ocean") ou biome-tag ("#minecraft:is_ocean")
        public List<String>     biomes = new ArrayList<>();
        public List<PoolEntry>  pool   = new ArrayList<>();
    }

    public static class PoolEntry {
        public String species;
        public int    weight = 10;
        public PoolEntry() {}
        public PoolEntry(String s, int w) { species = s; weight = w; }
    }

    // ── Instance statique ─────────────────────────────────────────────

    private static LegendarySpawnConfig INSTANCE;

    public static LegendarySpawnConfig get() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    public static void load() {
        Path p = FMLPaths.CONFIGDIR.get().resolve(FILE);
        if (!Files.exists(p)) {
            INSTANCE = defaults();
            save();
            LOGGER.info("[LegendarySpawn] {} créé avec les valeurs par défaut.", FILE);
            return;
        }
        try (Reader r = Files.newBufferedReader(p)) {
            INSTANCE = GSON.fromJson(r, LegendarySpawnConfig.class);
            LOGGER.info("[LegendarySpawn] Config chargée ({}).", FILE);
        } catch (Exception ex) {
            LOGGER.error("[LegendarySpawn] Erreur lecture config, valeurs par défaut utilisées : {}", ex.getMessage());
            INSTANCE = defaults();
        }
    }

    public static void save() {
        Path p = FMLPaths.CONFIGDIR.get().resolve(FILE);
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) { GSON.toJson(INSTANCE, w); }
        } catch (Exception ex) {
            LOGGER.error("[LegendarySpawn] Impossible d'écrire {} : {}", FILE, ex.getMessage());
        }
    }

    // ── Valeurs par défaut ────────────────────────────────────────────

    private static LegendarySpawnConfig defaults() {
        LegendarySpawnConfig c = new LegendarySpawnConfig();

        BiomeEntry ocean = new BiomeEntry();
        ocean.biomes = List.of(
            "minecraft:ocean", "minecraft:deep_ocean",
            "minecraft:warm_ocean", "minecraft:lukewarm_ocean", "minecraft:cold_ocean",
            "minecraft:frozen_ocean", "minecraft:deep_lukewarm_ocean",
            "minecraft:deep_cold_ocean", "minecraft:deep_frozen_ocean"
        );
        ocean.pool = List.of(new PoolEntry("kyogre", 10), new PoolEntry("manaphy", 7), new PoolEntry("phione", 4));

        BiomeEntry forest = new BiomeEntry();
        forest.biomes = List.of(
            "minecraft:forest", "minecraft:birch_forest", "minecraft:old_growth_birch_forest",
            "minecraft:dark_forest", "minecraft:flower_forest"
        );
        forest.pool = List.of(new PoolEntry("celebi", 10), new PoolEntry("virizion", 8));

        BiomeEntry plains = new BiomeEntry();
        plains.biomes = List.of("minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow");
        plains.pool = List.of(new PoolEntry("jirachi", 10), new PoolEntry("shaymin", 8));

        BiomeEntry mountain = new BiomeEntry();
        mountain.biomes = List.of(
            "minecraft:jagged_peaks", "minecraft:frozen_peaks", "minecraft:stony_peaks",
            "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:windswept_forest"
        );
        mountain.pool = List.of(new PoolEntry("regigigas", 5), new PoolEntry("cobalion", 10), new PoolEntry("terrakion", 8));

        BiomeEntry desert = new BiomeEntry();
        desert.biomes = List.of("minecraft:desert", "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands");
        desert.pool = List.of(new PoolEntry("regirock", 10), new PoolEntry("landorus", 7));

        BiomeEntry jungle = new BiomeEntry();
        jungle.biomes = List.of("minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle", "minecraft:old_growth_pine_taiga");
        jungle.pool = List.of(new PoolEntry("entei", 8), new PoolEntry("raikou", 8));

        BiomeEntry snowy = new BiomeEntry();
        snowy.biomes = List.of(
            "minecraft:snowy_plains", "minecraft:ice_spikes",
            "minecraft:snowy_taiga", "minecraft:grove", "minecraft:snowy_slopes"
        );
        snowy.pool = List.of(new PoolEntry("articuno", 10), new PoolEntry("suicune", 8));

        BiomeEntry swamp = new BiomeEntry();
        swamp.biomes = List.of("minecraft:swamp", "minecraft:mangrove_swamp");
        swamp.pool = List.of(new PoolEntry("marshadow", 8), new PoolEntry("zygarde", 6));

        // ── Oh The Biomes We've Gone ──────────────────────────────────────

        BiomeEntry bwgForest = new BiomeEntry();
        bwgForest.biomes = List.of("#biomeswevegone:forest");
        bwgForest.pool = List.of(new PoolEntry("celebi", 10), new PoolEntry("virizion", 8), new PoolEntry("shaymin", 6));

        BiomeEntry bwgPlains = new BiomeEntry();
        bwgPlains.biomes = List.of("#biomeswevegone:plains");
        bwgPlains.pool = List.of(new PoolEntry("jirachi", 10), new PoolEntry("shaymin", 8));

        BiomeEntry bwgOcean = new BiomeEntry();
        bwgOcean.biomes = List.of("#biomeswevegone:ocean");
        bwgOcean.pool = List.of(new PoolEntry("kyogre", 10), new PoolEntry("manaphy", 7), new PoolEntry("phione", 4));

        BiomeEntry bwgMountain = new BiomeEntry();
        bwgMountain.biomes = List.of("#biomeswevegone:mountain");
        bwgMountain.pool = List.of(new PoolEntry("regigigas", 5), new PoolEntry("cobalion", 10), new PoolEntry("terrakion", 8));

        BiomeEntry bwgDesert = new BiomeEntry();
        bwgDesert.biomes = List.of("#biomeswevegone:desert");
        bwgDesert.pool = List.of(new PoolEntry("regirock", 10), new PoolEntry("landorus", 7), new PoolEntry("groudon", 5));

        BiomeEntry bwgJungle = new BiomeEntry();
        bwgJungle.biomes = List.of("#biomeswevegone:jungle");
        bwgJungle.pool = List.of(new PoolEntry("entei", 8), new PoolEntry("raikou", 8), new PoolEntry("celebi", 6));

        BiomeEntry bwgSnowy = new BiomeEntry();
        bwgSnowy.biomes = List.of("#biomeswevegone:snowy", "#biomeswevegone:icy", "#biomeswevegone:taiga");
        bwgSnowy.pool = List.of(new PoolEntry("articuno", 10), new PoolEntry("suicune", 8), new PoolEntry("regice", 7), new PoolEntry("kyurem", 5));

        BiomeEntry bwgSwamp = new BiomeEntry();
        bwgSwamp.biomes = List.of("#biomeswevegone:swamp");
        bwgSwamp.pool = List.of(new PoolEntry("marshadow", 8), new PoolEntry("zygarde", 6));

        BiomeEntry bwgSavanna = new BiomeEntry();
        bwgSavanna.biomes = List.of("#biomeswevegone:savanna");
        bwgSavanna.pool = List.of(new PoolEntry("zapdos", 10), new PoolEntry("entei", 8), new PoolEntry("ho_oh", 5));

        BiomeEntry bwgMagical = new BiomeEntry();
        bwgMagical.biomes = List.of("#biomeswevegone:magical");
        bwgMagical.pool = List.of(new PoolEntry("xerneas", 8), new PoolEntry("keldeo", 7), new PoolEntry("diancie", 6));

        BiomeEntry bwgBadlands = new BiomeEntry();
        bwgBadlands.biomes = List.of("#biomeswevegone:badlands");
        bwgBadlands.pool = List.of(new PoolEntry("regirock", 10), new PoolEntry("groudon", 5), new PoolEntry("landorus", 7));

        c.biomeMapping = new ArrayList<>(List.of(
            ocean, forest, plains, mountain, desert, jungle, snowy, swamp,
            bwgForest, bwgPlains, bwgOcean, bwgMountain, bwgDesert, bwgJungle,
            bwgSnowy, bwgSwamp, bwgSavanna, bwgMagical, bwgBadlands
        ));
        c.fallbackPool = new ArrayList<>(List.of(
            new PoolEntry("mew", 10), new PoolEntry("mewtwo", 5), new PoolEntry("arceus", 2)
        ));
        return c;
    }
}

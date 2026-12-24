package fr.creatmon.shop.legendary;

import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LegendarySpawnLogic {

    private static final Logger LOGGER = LoggerFactory.getLogger("creatmon_legendary");
    private static final Random RNG    = new Random();

    // ── État par cycle horaire ────────────────────────────────────────
    private static int spawnsThisHour = 0;

    // ── Cooldowns joueur (en mémoire, reset au redémarrage serveur) ───
    public static final Map<UUID, Long> playerCooldowns = new ConcurrentHashMap<>();

    // ── Suivi AFK (mis à jour par LegendarySpawnEvents chaque seconde) ─
    public static final Map<UUID, Long>   afkLastMoved = new ConcurrentHashMap<>();
    public static final Map<UUID, long[]> afkLastPos   = new ConcurrentHashMap<>();

    // ── Point d'entrée horaire ────────────────────────────────────────

    public static void doHourlySpawn(MinecraftServer server) {
        spawnsThisHour = 0;
        LegendarySpawnConfig cfg = LegendarySpawnConfig.get();
        if (!cfg.enabled) return;

        List<ServerPlayer> eligible = filterEligible(server, cfg);
        LOGGER.info("[LegendarySpawn] Tirage horaire — {} joueur(s) éligible(s).", eligible.size());

        for (ServerPlayer player : eligible) {
            if (cfg.maxSpawnsPerHour > 0 && spawnsThisHour >= cfg.maxSpawnsPerHour) {
                LOGGER.info("[LegendarySpawn] Plafond horaire ({}) atteint.", cfg.maxSpawnsPerHour);
                break;
            }
            double roll = RNG.nextDouble() * 100.0;
            if (roll >= cfg.spawnChancePercent) continue;

            LOGGER.info("[LegendarySpawn] Tirage réussi pour {} (roll {:.2f}% sur {:.2f}%).",
                player.getName().getString(), roll, cfg.spawnChancePercent);
            trySpawnForPlayer(server, player, cfg);
        }
    }

    // ── Filtrage des joueurs éligibles ────────────────────────────────

    private static List<ServerPlayer> filterEligible(MinecraftServer server, LegendarySpawnConfig cfg) {
        long now = System.currentTimeMillis();
        List<ServerPlayer> result = new ArrayList<>();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;

            String dimId = player.level().dimension().location().toString();
            if (!dimId.equals(cfg.resourceDimension)) continue;
            if (cfg.excludedDimensions.contains(dimId)) continue;

            if (cfg.cooldownMinutesPerPlayer > 0) {
                long lastSpawn = playerCooldowns.getOrDefault(player.getUUID(), 0L);
                if ((now - lastSpawn) < cfg.cooldownMinutesPerPlayer * 60_000L) continue;
            }

            if (cfg.afkThresholdMinutes > 0) {
                long lastMoved = afkLastMoved.getOrDefault(player.getUUID(), now);
                if ((now - lastMoved) > cfg.afkThresholdMinutes * 60_000L) continue;
            }

            result.add(player);
        }
        return result;
    }

    // ── Spawn pour un joueur spécifique ───────────────────────────────

    static void trySpawnForPlayer(MinecraftServer server, ServerPlayer player, LegendarySpawnConfig cfg) {
        ServerLevel world = (ServerLevel) player.level();
        Holder<Biome> biomeHolder = world.getBiome(player.blockPosition());
        String biomeId = biomeHolder.unwrapKey()
            .map(k -> k.location().toString())
            .orElse("unknown");

        List<LegendarySpawnConfig.PoolEntry> pool = resolvePool(biomeHolder, biomeId, cfg);
        if (pool == null || pool.isEmpty()) {
            LOGGER.warn("[LegendarySpawn] Aucun pool pour le biome '{}' et fallback vide → spawn annulé.", biomeId);
            return;
        }

        LegendarySpawnConfig.PoolEntry entry = weightedRandom(pool);
        int level = cfg.pokemonLevel.random(RNG);

        BlockPos safePos = findSafePos(world, player.blockPosition());
        if (safePos == null) {
            LOGGER.warn("[LegendarySpawn] Impossible de trouver une position sûre pour {}.", player.getName().getString());
            return;
        }

        boolean spawned = spawnCobblemon(world, safePos, entry.species, level);
        if (!spawned) return;

        spawnsThisHour++;
        playerCooldowns.put(player.getUUID(), System.currentTimeMillis());

        announce(server, player, entry.species, biomeId, cfg);
        playSpawnSound(player, cfg.spawnSound);

        LOGGER.info("[LegendarySpawn] {} niv.{} spawné en {} pour {} @ {}.",
            entry.species, level, biomeId, player.getName().getString(), safePos);
    }

    // ── Résolution du pool par biome ──────────────────────────────────

    private static List<LegendarySpawnConfig.PoolEntry> resolvePool(
            Holder<Biome> holder, String biomeId, LegendarySpawnConfig cfg) {
        for (LegendarySpawnConfig.BiomeEntry mapping : cfg.biomeMapping) {
            for (String pattern : mapping.biomes) {
                if (biomeMatches(holder, biomeId, pattern)) return mapping.pool;
            }
        }
        return cfg.fallbackPool.isEmpty() ? null : cfg.fallbackPool;
    }

    private static boolean biomeMatches(Holder<Biome> holder, String biomeId, String pattern) {
        if (pattern.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(pattern.substring(1));
            return tagId != null && holder.is(TagKey.create(Registries.BIOME, tagId));
        }
        return biomeId.equals(pattern);
    }

    // ── Sélection pondérée ────────────────────────────────────────────

    private static LegendarySpawnConfig.PoolEntry weightedRandom(List<LegendarySpawnConfig.PoolEntry> pool) {
        int total = pool.stream().mapToInt(e -> e.weight).sum();
        if (total <= 0) return pool.get(RNG.nextInt(pool.size()));
        int roll = RNG.nextInt(total);
        int cumul = 0;
        for (LegendarySpawnConfig.PoolEntry e : pool) {
            cumul += e.weight;
            if (roll < cumul) return e;
        }
        return pool.get(pool.size() - 1);
    }

    // ── Recherche de position sûre ────────────────────────────────────

    static BlockPos findSafePos(ServerLevel world, BlockPos origin) {
        int range = 20;
        for (int attempt = 0; attempt < 100; attempt++) {
            int dx = RNG.nextInt(range * 2 + 1) - range;
            int dz = RNG.nextInt(range * 2 + 1) - range;
            int x  = origin.getX() + dx;
            int z  = origin.getZ() + dz;

            int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= world.getMinBuildHeight() || y >= world.getMaxBuildHeight() - 2) continue;

            BlockPos pos   = new BlockPos(x, y, z);
            BlockState feet = world.getBlockState(pos);
            BlockState head = world.getBlockState(pos.above());
            BlockState floor = world.getBlockState(pos.below());

            if (feet.isAir()
                && head.isAir()
                && floor.isSolid()
                && !floor.liquid()
                && !world.getFluidState(pos).is(FluidTags.LAVA)
                && !world.getFluidState(pos.below()).is(FluidTags.LAVA)) {
                return pos;
            }
        }
        return null;
    }

    // ── Spawn Cobblemon ───────────────────────────────────────────────

    static boolean spawnCobblemon(ServerLevel world, BlockPos pos, String speciesName, int lvl) {
        // 1. API directe Cobblemon
        try {
            Species species = PokemonSpecies.INSTANCE.getByName(speciesName);
            if (species == null) {
                LOGGER.warn("[LegendarySpawn] Espèce inconnue dans le registry Cobblemon : '{}'.", speciesName);
                return false;
            }
            PokemonEntity entity = CobblemonEntities.POKEMON.create(world);
            if (entity == null) throw new IllegalStateException("EntityType.create() a retourné null");
            entity.getPokemon().setSpecies(species);
            entity.getPokemon().setLevel(lvl);
            entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            if (world.addFreshEntity(entity)) return true;
        } catch (Exception e) {
            LOGGER.warn("[LegendarySpawn] API directe échouée ({}), tentative commande fallback.", e.getMessage());
        }
        // 2. Fallback : commande /pokespawn
        return spawnViaCommand(world, pos, speciesName, lvl);
    }

    private static boolean spawnViaCommand(ServerLevel world, BlockPos pos, String species, int lvl) {
        String cmd = String.format("pokespawn %s level=%d %d %d %d",
            species, lvl, pos.getX(), pos.getY(), pos.getZ());
        try {
            world.getServer().getCommands().getDispatcher().execute(
                cmd,
                world.getServer().createCommandSourceStack()
                    .withLevel(world)
                    .withPosition(Vec3.atCenterOf(pos))
                    .withSuppressedOutput()
            );
            return true;
        } catch (Exception ex) {
            LOGGER.error("[LegendarySpawn] Fallback commande échoué : '{}' — {}", cmd, ex.getMessage());
            return false;
        }
    }

    // ── Annonce ───────────────────────────────────────────────────────

    private static void announce(MinecraftServer server, ServerPlayer player,
            String species, String biomeId, LegendarySpawnConfig cfg) {
        String biomeName   = formatBiomeName(biomeId);
        String speciesName = formatSpeciesName(species);

        String personal = cfg.announcement.playerMessage
            .replace("{player}", player.getName().getString())
            .replace("{biome}",  biomeName)
            .replace("{pokemon}", speciesName);

        switch (cfg.announcement.mode) {
            case "global" -> {
                String msg = cfg.announcement.globalMessage
                    .replace("{player}", player.getName().getString())
                    .replace("{biome}",  biomeName)
                    .replace("{pokemon}", speciesName);
                server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
                player.sendSystemMessage(Component.literal(personal));
            }
            case "resource_dim" -> {
                String msg = cfg.announcement.globalMessage
                    .replace("{player}", player.getName().getString())
                    .replace("{biome}",  biomeName)
                    .replace("{pokemon}", speciesName);
                Component broadcast = Component.literal(msg);
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    if (p.level().dimension().location().toString().equals(cfg.resourceDimension)) {
                        p.sendSystemMessage(broadcast);
                    }
                }
                // Message perso en plus du broadcast (sauf si le joueur est dans la dim ressource, il a déjà le broadcast)
                player.sendSystemMessage(Component.literal(personal));
            }
            case "player_only" ->
                player.sendSystemMessage(Component.literal(personal));
            case "none" -> {}
        }
    }

    private static void playSpawnSound(ServerPlayer player, String soundId) {
        try {
            ResourceLocation rl = ResourceLocation.tryParse(soundId);
            if (rl == null) return;
            SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(rl);
            if (sound == null) return;
            player.playNotifySound(sound, SoundSource.AMBIENT, 1.5f, 0.8f);
        } catch (Exception e) {
            LOGGER.warn("[LegendarySpawn] Son invalide ou introuvable : '{}'.", soundId);
        }
    }

    // ── Utilitaires ───────────────────────────────────────────────────

    private static String formatBiomeName(String biomeId) {
        String local = biomeId.contains(":") ? biomeId.substring(biomeId.indexOf(':') + 1) : biomeId;
        return capitalize(local.replace("_", " "));
    }

    private static String formatSpeciesName(String species) {
        return capitalize(species.replace("_", " "));
    }

    private static String capitalize(String s) {
        String[] words = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                sb.append(w.substring(1).toLowerCase());
                sb.append(' ');
            }
        }
        return sb.toString().trim();
    }

    public static int getSpawnsThisHour() { return spawnsThisHour; }
}

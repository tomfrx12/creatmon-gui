package fr.creatmon.shop.legendary;

import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.CreatmonShop;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class LegendarySpawnEvents {

    private static int tickAcc = 0;
    private static final int AFK_CHECK_INTERVAL = 20; // 1 seconde

    // ── Lifecycle ─────────────────────────────────────────────────────

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        LegendarySpawnConfig.load();
        LegendarySpawnScheduler.start(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        LegendarySpawnScheduler.stop();
    }

    // ── Suivi AFK (compare position chaque seconde) ───────────────────

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickAcc < AFK_CHECK_INTERVAL) return;
        tickAcc = 0;
        long now = System.currentTimeMillis();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            long[] cur  = new long[]{ (long)(player.getX() * 100), (long)(player.getY() * 100), (long)(player.getZ() * 100) };
            long[] last = LegendarySpawnLogic.afkLastPos.get(uuid);
            if (last == null || last[0] != cur[0] || last[1] != cur[1] || last[2] != cur[2]) {
                LegendarySpawnLogic.afkLastMoved.put(uuid, now);
                LegendarySpawnLogic.afkLastPos.put(uuid, cur);
            }
        }
    }

    // ── Commandes /admin legtimer ──────────────────────────────────────

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("admin")
                .requires(AdminUtils::isAdmin)
                .then(Commands.literal("legtimer")

                    // /admin legtimer reload
                    .then(Commands.literal("reload")
                        .executes(ctx -> {
                            LegendarySpawnScheduler.reload();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                "§a[LegendarySpawn] Config rechargée et scheduler replanifié."), true);
                            return 1;
                        }))

                    // /admin legtimer force  → tirage global
                    .then(Commands.literal("force")
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                "§e[LegendarySpawn] Déclenchement forcé du tirage horaire..."), true);
                            LegendarySpawnLogic.doHourlySpawn(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                "§a[LegendarySpawn] Tirage terminé (" +
                                LegendarySpawnLogic.getSpawnsThisHour() + " spawn(s))."), true);
                            return 1;
                        })
                        // /admin legtimer force <joueur>  → spawn garanti pour ce joueur
                        .then(Commands.argument("joueur", EntityArgument.player())
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "joueur");
                                LegendarySpawnConfig cfg = LegendarySpawnConfig.get();
                                LegendarySpawnLogic.trySpawnForPlayer(ctx.getSource().getServer(), target, cfg);
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[LegendarySpawn] Spawn forcé pour §f" + target.getName().getString() + "§a."), true);
                                return 1;
                            })))

                    // /admin legtimer status
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            LegendarySpawnConfig cfg = LegendarySpawnConfig.get();
                            ZoneId zone;
                            try { zone = ZoneId.of(cfg.timezone); } catch (Exception e) { zone = ZoneId.of("UTC"); }
                            String nextStr = Instant.ofEpochMilli(LegendarySpawnScheduler.nextFireEpochMs())
                                .atZone(zone)
                                .format(DateTimeFormatter.ofPattern("HH:mm:ss z"));
                            long cooldownCount = LegendarySpawnLogic.playerCooldowns.values().stream()
                                .filter(t -> System.currentTimeMillis() - t < (long) cfg.cooldownMinutesPerPlayer * 60_000L)
                                .count();
                            var src = ctx.getSource();
                            src.sendSuccess(() -> Component.literal("§6[LegendarySpawn] Status :"), false);
                            src.sendSuccess(() -> Component.literal("  Activé         : " + (cfg.enabled ? "§aoui" : "§cnon")), false);
                            src.sendSuccess(() -> Component.literal("  Timezone        : §f" + cfg.timezone), false);
                            src.sendSuccess(() -> Component.literal("  Dimension       : §f" + cfg.resourceDimension), false);
                            src.sendSuccess(() -> Component.literal("  Prochain tirage : §f" + nextStr), false);
                            src.sendSuccess(() -> Component.literal("  Chance          : §f" + cfg.spawnChancePercent + "%"), false);
                            src.sendSuccess(() -> Component.literal("  Plafond/heure   : §f" + (cfg.maxSpawnsPerHour == 0 ? "illimité" : cfg.maxSpawnsPerHour)), false);
                            src.sendSuccess(() -> Component.literal("  Cooldown joueur : §f" + cfg.cooldownMinutesPerPlayer + " min"), false);
                            src.sendSuccess(() -> Component.literal("  AFK seuil       : §f" + cfg.afkThresholdMinutes + " min"), false);
                            src.sendSuccess(() -> Component.literal("  Spawns/heure    : §f" + LegendarySpawnLogic.getSpawnsThisHour()), false);
                            src.sendSuccess(() -> Component.literal("  En cooldown     : §f" + cooldownCount + " joueur(s)"), false);
                            return 1;
                        }))
                )
        );
    }
}

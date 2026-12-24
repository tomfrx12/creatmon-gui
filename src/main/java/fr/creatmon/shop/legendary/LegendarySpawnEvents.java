package fr.creatmon.shop.legendary;

import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.network.LegtimerStatusPacket;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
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
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer admin)) {
                                ctx.getSource().sendFailure(Component.literal("Commande joueur uniquement."));
                                return 0;
                            }
                            LegendarySpawnConfig cfg = LegendarySpawnConfig.get();
                            MinecraftServer server = ctx.getSource().getServer();
                            long now = System.currentTimeMillis();

                            List<LegtimerStatusPacket.PlayerStatus> playerStatuses = new ArrayList<>();
                            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                                if (!p.level().dimension().location().toString().equals(cfg.resourceDimension)) continue;
                                UUID uuid = p.getUUID();
                                String status;
                                boolean afk = cfg.afkThresholdMinutes > 0
                                    && (now - LegendarySpawnLogic.afkLastMoved.getOrDefault(uuid, now)) > (long) cfg.afkThresholdMinutes * 60_000L;
                                if (afk) {
                                    status = "AFK";
                                } else if (cfg.cooldownMinutesPerPlayer > 0) {
                                    long elapsed = now - LegendarySpawnLogic.playerCooldowns.getOrDefault(uuid, 0L);
                                    long cooldownMs = (long) cfg.cooldownMinutesPerPlayer * 60_000L;
                                    status = elapsed < cooldownMs
                                        ? "cooldown " + ((cooldownMs - elapsed) / 60_000L + 1) + " min"
                                        : "éligible";
                                } else {
                                    status = "éligible";
                                }
                                playerStatuses.add(new LegtimerStatusPacket.PlayerStatus(p.getName().getString(), status));
                            }

                            PacketDistributor.sendToPlayer(admin, new LegtimerStatusPacket(
                                cfg.enabled,
                                cfg.resourceDimension,
                                LegendarySpawnScheduler.nextFireEpochMs(),
                                cfg.spawnChancePercent,
                                cfg.maxSpawnsPerHour,
                                LegendarySpawnLogic.getSpawnsThisHour(),
                                cfg.cooldownMinutesPerPlayer,
                                cfg.afkThresholdMinutes,
                                playerStatuses
                            ));
                            return 1;
                        }))
                )
        );
    }
}

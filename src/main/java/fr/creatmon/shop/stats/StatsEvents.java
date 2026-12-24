package fr.creatmon.shop.stats;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.BalanceCommands;
import fr.creatmon.shop.legendary.LegendarySpawnConfig;
import fr.creatmon.shop.legendary.LegendarySpawnLogic;
import fr.creatmon.shop.legendary.LegendarySpawnScheduler;
import fr.creatmon.shop.network.StatsSyncPacket;
import fr.creatmon.shop.pass.PassEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class StatsEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("stats")
            .executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                var s = player.getStats();
                PacketDistributor.sendToPlayer(player, new StatsSyncPacket(
                    BalanceCommands.getBalance(player),
                    s.getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 20L,
                    s.getValue(Stats.CUSTOM.get(Stats.DEATHS)),
                    s.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)),
                    s.getValue(Stats.CUSTOM.get(Stats.PLAYER_KILLS)),
                    s.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) / 100L,
                    PassEvents.trackStates(player),
                    LegendarySpawnScheduler.nextFireEpochMs(),
                    legStatus(player)
                ));
                return 1;
            }));
    }

    private static String legStatus(ServerPlayer player) {
        LegendarySpawnConfig cfg = LegendarySpawnConfig.get();
        if (!cfg.enabled) return "désactivé";

        String dimId = player.level().dimension().location().toString();
        if (!dimId.equals(cfg.resourceDimension)) return "hors dimension";

        long now = System.currentTimeMillis();

        if (cfg.afkThresholdMinutes > 0) {
            long lastMoved = LegendarySpawnLogic.afkLastMoved.getOrDefault(player.getUUID(), now);
            if ((now - lastMoved) > (long) cfg.afkThresholdMinutes * 60_000L) return "AFK";
        }

        if (cfg.cooldownMinutesPerPlayer > 0) {
            long lastSpawn = LegendarySpawnLogic.playerCooldowns.getOrDefault(player.getUUID(), 0L);
            long elapsed = now - lastSpawn;
            long cooldownMs = (long) cfg.cooldownMinutesPerPlayer * 60_000L;
            if (elapsed < cooldownMs) {
                long remaining = (cooldownMs - elapsed) / 60_000L + 1;
                return "cooldown " + remaining + " min";
            }
        }

        return "éligible";
    }
}

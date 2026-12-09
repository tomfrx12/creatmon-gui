package fr.creatmon.shop.stats;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.BalanceCommands;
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
                    PassEvents.trackStates(player)
                ));
                return 1;
            }));
    }
}

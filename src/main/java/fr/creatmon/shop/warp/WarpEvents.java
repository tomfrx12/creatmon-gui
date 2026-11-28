package fr.creatmon.shop.warp;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.network.WarpSyncPacket;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class WarpEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var d = event.getDispatcher();

        d.register(Commands.literal("warps")
            .executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                PacketDistributor.sendToPlayer(player,
                    new WarpSyncPacket(WarpStore.get(player.server).getAll()));
                return 1;
            }));

        d.register(Commands.literal("setwarp")
            .executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                WarpStore.get(player.server).setWarp(
                    player.getStringUUID(),
                    player.getName().getString(),
                    player.level().dimension().location().toString(),
                    player.getX(), player.getY(), player.getZ()
                );
                player.sendSystemMessage(Component.literal("§a[Warps] Warp d'île défini."));
                return 1;
            }));

        d.register(Commands.literal("delwarp")
            .executes(ctx -> {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                boolean removed = WarpStore.get(player.server).removeWarp(player.getStringUUID());
                player.sendSystemMessage(Component.literal(removed
                    ? "§a[Warps] Votre warp a été supprimé."
                    : "§c[Warps] Vous n'avez pas de warp défini."));
                return 1;
            }));
    }
}

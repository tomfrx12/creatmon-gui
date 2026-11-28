package fr.creatmon.shop.auction;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.network.BalanceUtils;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class AuctionEvents {

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        AuctionData.setRegistries(event.getServer().registryAccess());
        AuctionData.load();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("ah")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                    AuctionOpener.openFor(player);
                    return 1;
                }));

        event.getDispatcher().register(
            Commands.literal("balance")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                    int bal = player.getPersistentData().getInt(BALANCE_KEY);
                    player.sendSystemMessage(Component.literal("§aSolde : §e" + bal + " €"));
                    BalanceUtils.sendSync(player);
                    return 1;
                })
                .then(Commands.literal("set")
                    .requires(src -> src.hasPermission(4))
                    .then(Commands.argument("joueur", EntityArgument.player())
                        .then(Commands.argument("montant", IntegerArgumentType.integer(0))
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "joueur");
                                int amount = IntegerArgumentType.getInteger(ctx, "montant");
                                target.getPersistentData().putInt(BALANCE_KEY, amount);
                                BalanceUtils.sendSync(target);
                                target.sendSystemMessage(Component.literal("§aSolde mis à jour : §e" + amount + " €"));
                                ctx.getSource().sendSuccess(() -> Component.literal("§a" + target.getName().getString() + " → " + amount + " €"), true);
                                return 1;
                            }))))
                .then(Commands.literal("add")
                    .requires(src -> src.hasPermission(4))
                    .then(Commands.argument("joueur", EntityArgument.player())
                        .then(Commands.argument("montant", IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "joueur");
                                int amount = IntegerArgumentType.getInteger(ctx, "montant");
                                int cur = target.getPersistentData().getInt(BALANCE_KEY);
                                target.getPersistentData().putInt(BALANCE_KEY, cur + amount);
                                BalanceUtils.sendSync(target);
                                target.sendSystemMessage(Component.literal("§a+" + amount + " € reçus ! Solde : §e" + (cur + amount) + " €"));
                                ctx.getSource().sendSuccess(() -> Component.literal("§a" + target.getName().getString() + " +=" + amount + " € → " + (cur + amount) + " €"), true);
                                return 1;
                            })))));
    }

    private static final String   BALANCE_KEY      = "cinet_balance";
    private static final int      STARTING_BALANCE = 100;
    private static final Set<UUID> pendingSync     = new HashSet<>();

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Nouveaux joueurs ou joueurs sans solde initialisé (migration)
        if (!player.getPersistentData().contains(BALANCE_KEY)
                || player.getPersistentData().getInt(BALANCE_KEY) == 0) {
            player.getPersistentData().putInt(BALANCE_KEY, STARTING_BALANCE);
        }

        int pending = AuctionData.takePendingBalance(player.getUUID());
        if (pending > 0) {
            int bal = player.getPersistentData().getInt(BALANCE_KEY);
            player.getPersistentData().putInt(BALANCE_KEY, bal + pending);
            player.sendSystemMessage(Component.literal(
                "§a[AH] Revenus perçus pendant votre absence: §e+" + pending + " €"));
        }
        // Délai d'un tick — le client n'est pas encore prêt à recevoir des paquets custom au moment exact du login
        pendingSync.add(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (pendingSync.isEmpty()) return;
        var toRemove = new HashSet<UUID>();
        for (UUID uuid : pendingSync) {
            var player = event.getServer().getPlayerList().getPlayer(uuid);
            if (player != null) {
                fr.creatmon.shop.network.BalanceUtils.sendSync(player);
                fr.creatmon.shop.pass.PassEvents.sendSync(player, false, null);
                toRemove.add(uuid);
            }
        }
        pendingSync.removeAll(toRemove);
    }
}

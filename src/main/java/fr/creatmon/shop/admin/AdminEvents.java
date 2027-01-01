package fr.creatmon.shop.admin;

import com.mojang.brigadier.arguments.StringArgumentType;
import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.network.BalanceUtils;
import fr.creatmon.shop.pass.PassConfig;
import fr.creatmon.shop.pass.PassData;
import fr.creatmon.shop.pass.PassEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class AdminEvents {

    private static final Map<String, Integer> pendingStatsConfirm = new HashMap<>();

    // ── Préservation des données au respawn ───────────────────────────

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag src = event.getOriginal().getPersistentData();
        CompoundTag dst = event.getEntity().getPersistentData();
        for (String key : src.getAllKeys()) {
            if (shouldPreserve(key)) {
                Tag tag = src.get(key);
                if (tag != null) dst.put(key, tag.copy());
            }
        }
    }

    private static boolean shouldPreserve(String key) {
        return key.startsWith("creatmon_pass_")
            || key.startsWith("island_upgrade_")
            || key.startsWith("island")
            || key.equals("cinet_balance")
            || key.equals("caught_pokemon")
            || key.equals("starterItemsGiven"); // posé par KubeJS (items de départ au premier login)
    }

    // ── Commandes /admin ──────────────────────────────────────────────

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("admin")
                .requires(AdminUtils::isAdmin)

                // /admin stats reset <joueur|@a>  — triple confirmation
                .then(Commands.literal("stats")
                    .then(Commands.literal("reset")
                        .then(Commands.argument("cible", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String arg = StringArgumentType.getString(ctx, "cible");
                                var source = ctx.getSource();
                                String confirmKey = source.getTextName() + ":" + arg;
                                int stage = pendingStatsConfirm.getOrDefault(confirmKey, 0);

                                if (stage == 0) {
                                    pendingStatsConfirm.put(confirmKey, 1);
                                    source.sendSuccess(() -> Component.literal(
                                        "§e[Admin] Voulez-vous vraiment réinitialiser les stats de §f" + arg +
                                        "§e ? Relancez la commande pour confirmer."), false);
                                    return 0;
                                }
                                if (stage == 1) {
                                    pendingStatsConfirm.put(confirmKey, 2);
                                    source.sendSuccess(() -> Component.literal(
                                        "§c[Admin] Êtes-vous vraiment sûr ? Cette action est irréversible." +
                                        " Relancez la commande une dernière fois pour exécuter."), false);
                                    return 0;
                                }

                                pendingStatsConfirm.remove(confirmKey);
                                List<ServerPlayer> targets = resolvePlayers(arg,
                                    source.getServer().getPlayerList().getPlayers());
                                if (targets.isEmpty()) {
                                    source.sendFailure(Component.literal("§cAucun joueur trouvé : " + arg));
                                    return 0;
                                }
                                for (ServerPlayer player : targets) {
                                    resetStats(player);
                                    source.sendSuccess(() -> Component.literal(
                                        "§a[Admin] Stats réinitialisées pour §f" + player.getName().getString()), true);
                                }
                                return targets.size();
                            }))))

                // /admin pass reset <joueur|@a> <voie>
                .then(Commands.literal("pass")
                    .then(Commands.literal("reset")
                        .then(Commands.argument("cible", EntityArgument.players())
                            .then(Commands.argument("voie", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(PassConfig.TRACK_IDS, b))
                                .executes(ctx -> {
                                    var targets = EntityArgument.getPlayers(ctx, "cible");
                                    String track = StringArgumentType.getString(ctx, "voie");
                                    if (PassConfig.get(track) == null) {
                                        ctx.getSource().sendFailure(Component.literal(
                                            "§cVoie inconnue (cobblemon | create)"));
                                        return 0;
                                    }
                                    for (ServerPlayer player : targets) {
                                        PassData.reset(player, track);
                                        PassEvents.sendSync(player, false, null);
                                    }
                                    int n = targets.size();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                        "§a[Admin] Pass " + track + " réinitialisé pour §f" + n + " joueur(s)."), true);
                                    return n;
                                })))))

                // /admin ec reset <joueur|@a>
                .then(Commands.literal("ec")
                    .then(Commands.literal("reset")
                        .then(Commands.argument("cible", EntityArgument.players())
                            .executes(ctx -> {
                                var targets = EntityArgument.getPlayers(ctx, "cible");
                                for (ServerPlayer player : targets) {
                                    player.getEnderChestInventory().clearContent();
                                }
                                int n = targets.size();
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§a[Admin] Ender chest vidé pour §f" + n + " joueur(s)."), true);
                                return n;
                            }))))
        );
    }

    private static List<ServerPlayer> resolvePlayers(String arg, List<ServerPlayer> all) {
        if (arg.equals("@a") || arg.equals("@e")) return List.copyOf(all);
        return all.stream()
            .filter(p -> p.getName().getString().equalsIgnoreCase(arg))
            .toList();
    }

    private static void resetStats(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove("cinet_balance");
        data.remove("caught_pokemon");
        data.getAllKeys().stream()
            .filter(k -> k.startsWith("island_upgrade_"))
            .toList()
            .forEach(data::remove);
        for (String track : List.of("cobblemon", "create")) {
            PassData.reset(player, track);
            data.remove("creatmon_pass_carry_" + track);
        }
        BalanceUtils.sendSync(player);
    }
}

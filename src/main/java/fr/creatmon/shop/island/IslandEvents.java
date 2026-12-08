package fr.creatmon.shop.island;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.ShopCommands;
import fr.creatmon.shop.network.IslandOpenPacket;
import fr.creatmon.shop.network.BalanceUtils;
import fr.creatmon.shop.network.IslandPermsDataPacket;
import fr.creatmon.shop.network.IslandPlayerPermsPacket;
import fr.creatmon.shop.network.IslandPlayerPermsRequestPacket;
import fr.creatmon.shop.network.IslandPlayersPacket;
import fr.creatmon.shop.network.IslandUpgradeActionPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class IslandEvents {

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        IslandUpgradeConfig.load();
    }

    // Construit la liste d'entrées pour le packet à partir de la config JSON.
    // currentLevel = 0 partout tant que le système de données île n'est pas implémenté.
    private static List<IslandUpgradeDataPacket.UpgradeEntry> buildUpgrades(ServerPlayer player, int playerBalance) {
        return buildUpgrades(player, playerBalance, null, -1);
    }

    private static List<IslandUpgradeDataPacket.UpgradeEntry> buildUpgrades(ServerPlayer player, int playerBalance,
                                                                              String overrideId, int overrideLevel) {
        return IslandUpgradeConfig.get().stream().map(d -> {
            int level;
            if (d.id().equals(overrideId)) {
                level = overrideLevel;
            } else if (d.id().equals("size")) {
                level = Math.max(1, player.getPersistentData().getInt("island_level"));
            } else {
                level = player.getPersistentData().getInt("island_upgrade_" + d.id());
            }
            int cost  = d.costFor(level);
            return new IslandUpgradeDataPacket.UpgradeEntry(
                d.id(), d.name(), d.icon(), level, d.maxLevel(), cost, playerBalance >= cost, d.costs(), d.sizes());
        }).toList();
    }

    // Placeholder permissions — replace with real data once the permission system is implemented
    private static List<IslandPermsDataPacket.PermEntry> buildPerms() {
        return List.of(
            new IslandPermsDataPacket.PermEntry("build",    "Construire",        false, true),
            new IslandPermsDataPacket.PermEntry("break",    "Détruire",          false, true),
            new IslandPermsDataPacket.PermEntry("chests",   "Coffres",           false, true),
            new IslandPermsDataPacket.PermEntry("furnace",  "Fours & crafting",  false, true),
            new IslandPermsDataPacket.PermEntry("mobs",     "Tuer des mobs",     false, false),
            new IslandPermsDataPacket.PermEntry("levers",   "Leviers & Portes",  true,  true),
            new IslandPermsDataPacket.PermEntry("create",   "Machines Create",   false, false)
        );
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BalanceUtils.sendSync(player);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("is").requires(cs -> true)

                .then(Commands.literal("menu")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        PacketDistributor.sendToPlayer(player, new IslandOpenPacket());
                        return 1;
                    }))

                .then(Commands.literal("upgrade")
                    .executes(ctx -> sendUpgrade(ctx.getSource())))
                .then(Commands.literal("up")
                    .executes(ctx -> sendUpgrade(ctx.getSource())))

                .then(Commands.literal("permissions")
                    .executes(ctx -> sendPerms(ctx.getSource())))
                .then(Commands.literal("perms")
                    .executes(ctx -> sendPerms(ctx.getSource())))

                // /is data <name> <level> <size> <owner|none>  [OP2]
                // Appelé par KubeJS via runCommandSilent pour écrire island_level/size/owner
                // directement dans getPersistentData() Java et déclencher le sync HUD.
                .then(Commands.literal("data")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("target", StringArgumentType.word())
                        .then(Commands.argument("level", IntegerArgumentType.integer(0))
                            .then(Commands.argument("size", IntegerArgumentType.integer(0))
                                .then(Commands.argument("owner", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String targetName = StringArgumentType.getString(ctx, "target");
                                        ServerPlayer target = ctx.getSource().getServer()
                                            .getPlayerList().getPlayerByName(targetName);
                                        if (target == null) return 0;
                                        int level = IntegerArgumentType.getInteger(ctx, "level");
                                        int size  = IntegerArgumentType.getInteger(ctx, "size");
                                        String owner = StringArgumentType.getString(ctx, "owner");
                                        target.getPersistentData().putInt("island_level", level);
                                        target.getPersistentData().putInt("island_size",  size);
                                        target.getPersistentData().putString("island_owner",
                                            "none".equals(owner) ? "" : owner);
                                        BalanceUtils.sendSync(target);
                                        return 1;
                                    }))))))

                .then(Commands.literal("joueurs")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        List<String> names = ctx.getSource().getServer()
                            .getPlayerList().getPlayers().stream()
                            .map(p -> p.getName().getString())
                            .sorted()
                            .toList();
                        PacketDistributor.sendToPlayer(player, new IslandPlayersPacket(names));
                        return 1;
                    }))
        );
    }

    private static int sendUpgrade(CommandSourceStack ctx) {
        if (!(ctx.getEntity() instanceof ServerPlayer player)) return 0;
        int balance = ShopCommands.getBalance(player);
        PacketDistributor.sendToPlayer(player, new IslandUpgradeDataPacket(balance, buildUpgrades(player, balance)));
        return 1;
    }

    private static int sendPerms(CommandSourceStack ctx) {
        if (!(ctx.getEntity() instanceof ServerPlayer player)) return 0;
        // No island member system yet — only the owner
        List<String> names = List.of(player.getName().getString());
        PacketDistributor.sendToPlayer(player, new IslandPermsDataPacket(names, buildPerms()));
        return 1;
    }

    public static void handleUpgradeAction(IslandUpgradeActionPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;

            IslandUpgradeConfig.UpgradeDef def = IslandUpgradeConfig.get().stream()
                .filter(d -> d.id().equals(pkt.upgradeId()))
                .findFirst().orElse(null);
            if (def == null) return;

            int currentLevel;
            if (def.id().equals("size")) {
                currentLevel = Math.max(1, player.getPersistentData().getInt("island_level"));
            } else {
                currentLevel = player.getPersistentData().getInt("island_upgrade_" + def.id());
            }
            if (currentLevel >= def.maxLevel()) return;

            int cost    = def.costFor(currentLevel);
            int balance = ShopCommands.getBalance(player);
            if (balance < cost) return;

            ShopCommands.setBalance(player, balance - cost);

            int newBalance = ShopCommands.getBalance(player);
            if (def.id().equals("size")) {
                // KubeJS gère l'expansion des barrières et incrémente island_level (job PENDING ~40 ticks)
                // On envoie le packet avec le niveau optimiste (currentLevel+1) pour éviter l'affichage décalé
                player.getServer().getCommands().performPrefixedCommand(
                    player.createCommandSourceStack().withPermission(4),
                    "is upgrade execute"
                );
                PacketDistributor.sendToPlayer(player, new IslandUpgradeDataPacket(newBalance,
                    buildUpgrades(player, newBalance, "size", currentLevel + 1)));
            } else {
                player.getPersistentData().putInt("island_upgrade_" + def.id(), currentLevel + 1);
                PacketDistributor.sendToPlayer(player, new IslandUpgradeDataPacket(newBalance,
                    buildUpgrades(player, newBalance)));
            }
        });
    }

    public static void handlePlayerPermsRequest(IslandPlayerPermsRequestPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            // No island member system yet — only the owner
            List<String> names = List.of(player.getName().getString());
            var perms = buildPerms().stream()
                .map(e -> new IslandPermsDataPacket.PermEntry(e.id(), e.name(), false, false))
                .toList();
            PacketDistributor.sendToPlayer(player, new IslandPlayerPermsPacket(pkt.playerName(), names, perms));
        });
    }
}

package fr.creatmon.shop.island;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.BalanceCommands;
import fr.creatmon.shop.network.IslandOpenPacket;
import fr.creatmon.shop.network.BalanceUtils;
import fr.creatmon.shop.network.IslandPermsDataPacket;
import fr.creatmon.shop.network.IslandPermsTogglePacket;
import fr.creatmon.shop.network.IslandPlayerPermsPacket;
import fr.creatmon.shop.network.IslandPlayerPermsRequestPacket;
import fr.creatmon.shop.network.IslandPlayerPermsTogglePacket;
import fr.creatmon.shop.network.IslandPlayersPacket;
import fr.creatmon.shop.network.IslandUpgradeActionPacket;
import fr.creatmon.shop.network.IslandUpgradeDataPacket;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    private static IslandPermsDataPacket buildPermsPacket(ServerPlayer player, IslandDataStore store) {
        String ownerName = player.getPersistentData().getString("island_owner");
        if (ownerName.isEmpty()) ownerName = player.getName().getString();
        boolean isOwner = ownerName.equals(player.getName().getString());

        List<IslandPermsDataPacket.PermEntry> permList = new ArrayList<>();
        for (IslandPerm p : IslandPerm.values()) {
            int minRole = store.getMinRole(ownerName, p);
            permList.add(new IslandPermsDataPacket.PermEntry(p.id, p.displayName, minRole));
        }

        List<IslandPermsDataPacket.MemberEntry> memberList = new ArrayList<>();
        memberList.add(new IslandPermsDataPacket.MemberEntry(ownerName, IslandRole.FONDATEUR.level));
        for (Map.Entry<String, Integer> e : store.getMembers(ownerName).entrySet()) {
            memberList.add(new IslandPermsDataPacket.MemberEntry(e.getKey(), e.getValue()));
        }

        return new IslandPermsDataPacket(isOwner, permList, memberList);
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

                // /is invite <joueur>
                .then(Commands.literal("invite")
                    .then(Commands.argument("joueur", StringArgumentType.word())
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                            String targetName = StringArgumentType.getString(ctx, "joueur");
                            IslandDataStore store = IslandDataStore.get(ctx.getSource().getServer());
                            String ownerName = player.getName().getString();
                            store.setMemberRole(ownerName, targetName, IslandRole.MEMBRE.level);
                            player.sendSystemMessage(Component.literal("§a[Île] §f" + targetName + " §aajouté comme membre."));
                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(targetName);
                            if (target != null) target.sendSystemMessage(Component.literal("§a[Île] Vous avez été invité sur l'île de §f" + ownerName + "§a."));
                            return 1;
                        })))

                // /is kick <joueur>
                .then(Commands.literal("kick")
                    .then(Commands.argument("joueur", StringArgumentType.word())
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                            String targetName = StringArgumentType.getString(ctx, "joueur");
                            IslandDataStore store = IslandDataStore.get(ctx.getSource().getServer());
                            String ownerName = player.getName().getString();
                            store.removeMember(ownerName, targetName);
                            player.sendSystemMessage(Component.literal("§e[Île] §f" + targetName + " §eexpulsé de l'île."));
                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(targetName);
                            if (target != null) target.sendSystemMessage(Component.literal("§e[Île] Vous avez été expulsé de l'île de §f" + ownerName + "§e."));
                            return 1;
                        })))

                // /is role <joueur> <role>
                .then(Commands.literal("role")
                    .then(Commands.argument("joueur", StringArgumentType.word())
                        .then(Commands.argument("role", StringArgumentType.word())
                            .executes(ctx -> {
                                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                                String targetName = StringArgumentType.getString(ctx, "joueur");
                                String roleName   = StringArgumentType.getString(ctx, "role").toLowerCase();
                                IslandRole newRole = null;
                                for (IslandRole r : IslandRole.values()) {
                                    if (r.name().toLowerCase().equals(roleName) || r.displayName.toLowerCase().equals(roleName)) {
                                        newRole = r; break;
                                    }
                                }
                                if (newRole == null || newRole == IslandRole.FONDATEUR) {
                                    ctx.getSource().sendFailure(Component.literal("Rôle invalide. Valeurs : visiteur, membre, contributeur, co_fondateur"));
                                    return 0;
                                }
                                IslandDataStore store = IslandDataStore.get(ctx.getSource().getServer());
                                String ownerName = player.getName().getString();
                                store.setMemberRole(ownerName, targetName, newRole.level);
                                player.sendSystemMessage(Component.literal("§a[Île] Rôle de §f" + targetName + " §adéfini à §f" + newRole.displayName));
                                return 1;
                            }))))

                // /is data <name> <level> <size> <owner|none>  [OP2]
                // Appelé par KubeJS via runCommandSilent pour écrire island_level/size/owner
                // directement dans getPersistentData() Java et déclencher le sync HUD.
                .then(Commands.literal("data")
                    .requires(AdminUtils::isAdmin)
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

        );
    }

    private static int sendUpgrade(CommandSourceStack ctx) {
        if (!(ctx.getEntity() instanceof ServerPlayer player)) return 0;
        int balance = BalanceCommands.getBalance(player);
        PacketDistributor.sendToPlayer(player, new IslandUpgradeDataPacket(balance, buildUpgrades(player, balance)));
        return 1;
    }

    private static int sendPerms(CommandSourceStack ctx) {
        if (!(ctx.getEntity() instanceof ServerPlayer player)) return 0;
        IslandDataStore store = IslandDataStore.get(player.getServer());
        PacketDistributor.sendToPlayer(player, buildPermsPacket(player, store));
        return 1;
    }

    public static void handlePermToggle(IslandPermsTogglePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            IslandDataStore store = IslandDataStore.get(player.getServer());
            String ownerName = player.getName().getString();
            int clamped = Math.max(IslandRole.VISITEUR.level, Math.min(IslandRole.FONDATEUR.level, pkt.newRole()));
            store.setMinRole(ownerName, pkt.permId(), clamped);
            PacketDistributor.sendToPlayer(player, buildPermsPacket(player, store));
        });
    }

    public static void handlePlayerRoleToggle(IslandPlayerPermsTogglePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            IslandDataStore store = IslandDataStore.get(player.getServer());
            String ownerName = player.getName().getString();
            int clamped = Math.max(IslandRole.VISITEUR.level, Math.min(IslandRole.CO_FONDATEUR.level, pkt.newRole()));
            store.setMemberRole(ownerName, pkt.playerName(), clamped);
            PacketDistributor.sendToPlayer(player, buildPermsPacket(player, store));
        });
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
            int balance = BalanceCommands.getBalance(player);
            if (balance < cost) return;

            BalanceCommands.setBalance(player, balance - cost);

            int newBalance = BalanceCommands.getBalance(player);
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
        // No longer used — GUI now embedded in IslandPermsScreen
    }
}

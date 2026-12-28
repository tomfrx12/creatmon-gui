package fr.creatmon.shop.island;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.BalanceCommands;
import fr.creatmon.shop.network.IslandBankDataPacket;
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
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.util.Set;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class IslandEvents {

    private static final Map<String, String> pendingInvites = new HashMap<>();
    // key = target player name, value = owner name

    private static final Map<String, String> pendingTpa = new HashMap<>();
    // key = target (celui qui reçoit), value = requester (celui qui veut se TP)

    private static final Map<String, Long> tpaCooldowns = new HashMap<>();
    // key = requester, value = System.currentTimeMillis() du dernier /tpa envoyé
    private static final long TPA_CD_MS = 5_000L;

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        IslandUpgradeConfig.load();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        String playerName = player.getName().getString();
        String memberOf = player.getPersistentData().getString("island_member_of");
        if (memberOf.isEmpty()) return;
        IslandDataStore store = IslandDataStore.get(player.getServer());
        if (!store.getMembers(memberOf).containsKey(playerName)) {
            // Kicked while offline — clean up
            player.getPersistentData().remove("island_member_of");
            player.getPersistentData().remove("island_owner");
            try {
                player.getServer().getCommands().getDispatcher()
                    .execute("is clearmember " + playerName,
                        player.getServer().createCommandSourceStack().withPermission(4));
            } catch (Exception ignored) {}
        }
    }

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
            int cost = d.costFor(level);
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

                .then(Commands.literal("banque")
                    .executes(ctx -> sendBank(ctx.getSource())))
                .then(Commands.literal("bank")
                    .executes(ctx -> sendBank(ctx.getSource())))

                .then(Commands.literal("permissions")
                    .executes(ctx -> sendPerms(ctx.getSource())))
                .then(Commands.literal("perms")
                    .executes(ctx -> sendPerms(ctx.getSource())))
                .then(Commands.literal("perm")
                    .executes(ctx -> sendPerms(ctx.getSource())))

                // /is invite <joueur> — envoie une invitation avec boutons Accepter/Refuser
                .then(Commands.literal("invite")
                    .then(Commands.argument("joueur", StringArgumentType.word())
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                            String targetName = StringArgumentType.getString(ctx, "joueur");
                            String playerName = player.getName().getString();

                            // Déterminer l'île associée : propriétaire ou membre avec perm INVITER
                            boolean isOwner = player.getPersistentData().contains("island_owns")
                                || player.getPersistentData().getInt("island_level") >= 1;
                            String javaIslandOwner = player.getPersistentData().getString("island_owner");
                            boolean onSomeoneIsland = !javaIslandOwner.isEmpty() && !javaIslandOwner.equals(playerName);

                            String ownerName;
                            if (isOwner) {
                                ownerName = playerName;
                            } else if (onSomeoneIsland) {
                                IslandDataStore storeInv = IslandDataStore.get(ctx.getSource().getServer());
                                if (!storeInv.canDo(javaIslandOwner, playerName, IslandPerm.INVITER)) {
                                    player.sendSystemMessage(Component.literal("§cVous n'avez pas la permission d'inviter sur cette île."));
                                    return 0;
                                }
                                ownerName = javaIslandOwner;
                            } else {
                                player.sendSystemMessage(Component.literal("§cVous devez posséder une île pour inviter des joueurs."));
                                return 0;
                            }

                            if (targetName.equals(ownerName) || targetName.equals(playerName)) {
                                player.sendSystemMessage(Component.literal("§cVous ne pouvez pas inviter cette personne."));
                                return 0;
                            }
                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(targetName);
                            if (target == null) {
                                player.sendSystemMessage(Component.literal("§c" + targetName + " n'est pas connecté."));
                                return 0;
                            }

                            pendingInvites.put(targetName, ownerName);

                            var accept = Component.literal(" §a[✓ Accepter]").withStyle(s ->
                                s.withColor(ChatFormatting.GREEN).withBold(true)
                                 .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/is accept")));
                            var decline = Component.literal(" §c[✗ Refuser]").withStyle(s ->
                                s.withColor(ChatFormatting.RED).withBold(true)
                                 .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/is decline")));
                            var msg = Component.literal("§6[Île] §f" + ownerName + " §6vous invite sur son île.");
                            target.sendSystemMessage(msg.copy().append(accept).append(decline));

                            String inviterLabel = playerName.equals(ownerName) ? "" : " (via §f" + playerName + "§a)";
                            player.sendSystemMessage(Component.literal("§a[Île] Invitation envoyée à §f" + targetName + "§a" + inviterLabel + "."));
                            return 1;
                        })))

                // /is accept — accepter une invitation en attente
                .then(Commands.literal("accept")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String ownerName = pendingInvites.get(playerName);
                        if (ownerName == null) {
                            player.sendSystemMessage(Component.literal("§cAucune invitation en cours."));
                            return 0;
                        }
                        // Bloquer si déjà propriétaire d'une île
                        boolean hasOwnIsland = player.getPersistentData().contains("island_owns")
                            || player.getPersistentData().getInt("island_level") >= 1;
                        if (hasOwnIsland) {
                            player.sendSystemMessage(Component.literal(
                                "§cVous possédez déjà une île. Supprimez-la d'abord avec §f/is delete§c."));
                            return 0;
                        }
                        // Bloquer si déjà membre d'une autre île
                        String alreadyMember = player.getPersistentData().getString("island_member_of");
                        if (!alreadyMember.isEmpty()) {
                            player.sendSystemMessage(Component.literal(
                                "§cVous êtes déjà membre de l'île de §f" + alreadyMember
                                + "§c. Faites §f/is quitter§c d'abord."));
                            return 0;
                        }
                        pendingInvites.remove(playerName);
                        IslandDataStore store = IslandDataStore.get(ctx.getSource().getServer());
                        store.setMemberRole(ownerName, playerName, IslandRole.MEMBRE.level);
                        // Écrire dans Java persistentData (différent du store KubeJS)
                        player.getPersistentData().putString("island_member_of", ownerName);
                        try {
                            ctx.getSource().getServer().getCommands().getDispatcher()
                                .execute("is setmember " + playerName + " " + ownerName,
                                    ctx.getSource().getServer().createCommandSourceStack().withPermission(4));
                        } catch (Exception ignored) {}
                        player.sendSystemMessage(Component.literal(
                            "§a[Île] Vous avez rejoint l'île de §f" + ownerName + "§a ! Faites §f/is§a pour vous y téléporter."));
                        ServerPlayer owner = ctx.getSource().getServer().getPlayerList().getPlayerByName(ownerName);
                        if (owner != null) owner.sendSystemMessage(Component.literal("§a[Île] §f" + playerName + " §aa rejoint votre île !"));
                        return 1;
                    }))

                // /is decline — refuser une invitation
                .then(Commands.literal("decline")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String ownerName = pendingInvites.remove(playerName);
                        if (ownerName == null) {
                            player.sendSystemMessage(Component.literal("§cAucune invitation en cours."));
                            return 0;
                        }
                        player.sendSystemMessage(Component.literal("§7[Île] Invitation refusée."));
                        ServerPlayer owner = ctx.getSource().getServer().getPlayerList().getPlayerByName(ownerName);
                        if (owner != null) owner.sendSystemMessage(Component.literal("§e[Île] §f" + playerName + " §ea refusé votre invitation."));
                        return 1;
                    }))

                // /is quitter — quitter l'île dont on est membre
                .then(Commands.literal("quitter")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String ownerName = player.getPersistentData().getString("island_member_of");
                        if (ownerName.isEmpty()) {
                            // Fallback : island_owner != playerName (set par tick handler quand sur une île)
                            String cur = player.getPersistentData().getString("island_owner");
                            if (!cur.isEmpty() && !cur.equals(playerName)) ownerName = cur;
                        }
                        if (ownerName.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§cVous n'êtes membre d'aucune île."));
                            return 0;
                        }
                        IslandDataStore storeQ = IslandDataStore.get(ctx.getSource().getServer());
                        storeQ.removeMember(ownerName, playerName);
                        player.getPersistentData().remove("island_member_of");
                        player.getPersistentData().remove("island_owner");
                        try {
                            ctx.getSource().getServer().getCommands().getDispatcher()
                                .execute("is clearmember " + playerName,
                                    ctx.getSource().getServer().createCommandSourceStack().withPermission(4));
                        } catch (Exception ignored) {}
                        player.sendSystemMessage(Component.literal("§7[Île] Vous avez quitté l'île de §f" + ownerName + "§7."));
                        ServerPlayer isOwner = ctx.getSource().getServer().getPlayerList().getPlayerByName(ownerName);
                        if (isOwner != null) isOwner.sendSystemMessage(Component.literal("§e[Île] §f" + playerName + " §ea quitté votre île."));
                        return 1;
                    }))

                // /is kick <joueur>
                .then(Commands.literal("kick")
                    .then(Commands.argument("joueur", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer p)) return builder.buildFuture();
                            IslandDataStore s = IslandDataStore.get(ctx.getSource().getServer());
                            s.getMembers(p.getName().getString()).keySet().forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(ctx -> {
                            if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                            String targetName = StringArgumentType.getString(ctx, "joueur");
                            IslandDataStore store = IslandDataStore.get(ctx.getSource().getServer());
                            String ownerName = player.getName().getString();
                            store.removeMember(ownerName, targetName);
                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(targetName);
                            if (target != null) {
                                target.getPersistentData().remove("island_member_of");
                                target.getPersistentData().remove("island_owner");
                            }
                            try {
                                ctx.getSource().getServer().getCommands().getDispatcher()
                                    .execute("is clearmember " + targetName,
                                        ctx.getSource().getServer().createCommandSourceStack().withPermission(4));
                            } catch (Exception ignored) {}
                            player.sendSystemMessage(Component.literal("§e[Île] §f" + targetName + " §eexpulsé de l'île."));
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
                                        String resolvedOwner = "none".equals(owner) ? "" : owner;
                                        target.getPersistentData().putString("island_owner", resolvedOwner);
                                        // Auto-réparer island_owns : si level >= 1 et owner == player, le joueur possède une île
                                        if (level >= 1 && resolvedOwner.equals(target.getName().getString())) {
                                            target.getPersistentData().putByte("island_owns", (byte) 1);
                                        } else if (resolvedOwner.isEmpty()) {
                                            target.getPersistentData().remove("island_owns");
                                        }
                                        BalanceUtils.sendSync(target);
                                        return 1;
                                    }))))))

                // /is setowned <player>  [admin] — marque qu'un joueur possède une île
                .then(Commands.literal("setowned")
                    .requires(AdminUtils::isAdmin)
                    .then(Commands.argument("target", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "target");
                            ServerPlayer t = ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
                            if (t != null) t.getPersistentData().putByte("island_owns", (byte) 1);
                            return 1;
                        })))

                // /is clearowned <player>  [admin] — efface le flag de propriété
                .then(Commands.literal("clearowned")
                    .requires(AdminUtils::isAdmin)
                    .then(Commands.argument("target", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "target");
                            ServerPlayer t = ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
                            if (t != null) t.getPersistentData().remove("island_owns");
                            return 1;
                        })))

        );

        // ── /tpa ──────────────────────────────────────────────────────────────────
        event.getDispatcher().register(
            Commands.literal("tpa").requires(cs -> true)

                // /tpa <joueur> — envoie une demande de TP
                .then(Commands.argument("joueur", StringArgumentType.word())
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String targetName = StringArgumentType.getString(ctx, "joueur");

                        if (targetName.equalsIgnoreCase(playerName)) {
                            player.sendSystemMessage(Component.literal("§cVous ne pouvez pas vous téléporter à vous-même."));
                            return 0;
                        }
                        ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(targetName);
                        if (target == null) {
                            player.sendSystemMessage(Component.literal("§c" + targetName + " n'est pas connecté."));
                            return 0;
                        }

                        Long lastTpa = tpaCooldowns.get(playerName);
                        if (lastTpa != null && System.currentTimeMillis() - lastTpa < TPA_CD_MS) {
                            long remaining = (TPA_CD_MS - (System.currentTimeMillis() - lastTpa) + 999) / 1000;
                            player.sendSystemMessage(Component.literal("§cAttendez encore " + remaining + "s avant d'envoyer une nouvelle demande."));
                            return 0;
                        }
                        tpaCooldowns.put(playerName, System.currentTimeMillis());
                        pendingTpa.put(targetName, playerName);

                        var accept = Component.literal(" §a[✓ Accepter]").withStyle(s ->
                            s.withColor(ChatFormatting.GREEN).withBold(true)
                             .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpa accept")));
                        var decline = Component.literal(" §c[✗ Refuser]").withStyle(s ->
                            s.withColor(ChatFormatting.RED).withBold(true)
                             .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpa decline")));

                        target.sendSystemMessage(Component.literal("§6[TP] §f" + playerName + " §6souhaite se téléporter à vous.").copy().append(accept).append(decline));
                        player.sendSystemMessage(Component.literal("§7[TP] Demande envoyée à §f" + targetName + "§7. En attente de réponse..."));
                        return 1;
                    }))

                // /tpa accept — accepte la dernière demande reçue
                .then(Commands.literal("accept")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String requesterName = pendingTpa.remove(playerName);
                        if (requesterName == null) {
                            player.sendSystemMessage(Component.literal("§cAucune demande de téléportation en attente."));
                            return 0;
                        }
                        ServerPlayer requester = ctx.getSource().getServer().getPlayerList().getPlayerByName(requesterName);
                        if (requester == null) {
                            player.sendSystemMessage(Component.literal("§c" + requesterName + " n'est plus connecté."));
                            return 0;
                        }
                        requester.teleportTo(
                            (ServerLevel) player.level(),
                            player.getX(), player.getY(), player.getZ(),
                            requester.getYRot(), requester.getXRot()
                        );
                        player.sendSystemMessage(Component.literal("§a[TP] Téléportation de §f" + requesterName + " §aacceptée."));
                        requester.sendSystemMessage(Component.literal("§a[TP] §f" + playerName + " §aa accepté votre demande !"));
                        return 1;
                    }))

                // /tpa decline — refuse la dernière demande reçue
                .then(Commands.literal("decline")
                    .executes(ctx -> {
                        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) return 0;
                        String playerName = player.getName().getString();
                        String requesterName = pendingTpa.remove(playerName);
                        if (requesterName == null) {
                            player.sendSystemMessage(Component.literal("§cAucune demande de téléportation en attente."));
                            return 0;
                        }
                        player.sendSystemMessage(Component.literal("§7[TP] Demande refusée."));
                        ServerPlayer requester = ctx.getSource().getServer().getPlayerList().getPlayerByName(requesterName);
                        if (requester != null)
                            requester.sendSystemMessage(Component.literal("§c[TP] §f" + playerName + " §ca refusé votre demande."));
                        return 1;
                    }))
        );
    }

    private static int sendBank(CommandSourceStack ctx) {
        if (!(ctx.getEntity() instanceof ServerPlayer player)) return 0;
        String ownerName = player.getPersistentData().getString("island_owner");
        boolean hasIsland = player.getPersistentData().contains("island_owns")
            || player.getPersistentData().getInt("island_level") >= 1;
        if (!hasIsland && ownerName.isEmpty()) {
            player.sendSystemMessage(Component.literal("§cVous n'avez pas d'île."));
            return 0;
        }
        String bankOwner = ownerName.isEmpty() ? player.getName().getString() : ownerName;
        IslandDataStore store = IslandDataStore.get(player.getServer());
        int personal = BalanceCommands.getBalance(player);
        int bank     = store.getBankBalance(bankOwner);
        boolean isOwner = bankOwner.equals(player.getName().getString());
        PacketDistributor.sendToPlayer(player, new IslandBankDataPacket(personal, bank, isOwner));
        return 1;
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

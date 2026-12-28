package fr.creatmon.shop.client;

import fr.creatmon.shop.auction.AuctionMenu;
import fr.creatmon.shop.network.*;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@OnlyIn(Dist.CLIENT)
public class ClientPacketHandlers {

    public static void handleAHSync(AHSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.containerMenu instanceof AuctionMenu menu) {
                menu.updateListings(pkt.listings());
                menu.updateInbox(pkt.inboxItems());
                menu.updateAvgPrices(pkt.avgPrices());
            }
            if (mc.screen instanceof AuctionScreen screen)
                screen.onSync();
        });
    }

    public static void handleChaseSync(ChaseSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof ChaseScreen screen) screen.onSync(pkt);
            else mc.setScreen(new ChaseScreen(pkt));
        });
    }

    public static void handleCraftSync(CraftSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof CraftScreen screen) screen.onSync(pkt);
            else mc.setScreen(new CraftScreen(pkt));
        });
    }

    public static void handleBalanceSync(BalanceSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ClientBalance.value          = pkt.balance();
            ClientBalance.caughtPokemon  = pkt.caughtPokemon();
            ClientBalance.islandOwner    = pkt.islandOwner();
            ClientBalance.islandLevel    = pkt.islandLevel();
            ClientBalance.islandSize     = pkt.islandSize();
            ClientBalance.initialized    = true;
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof ShopScreen s)
                s.getMenu().updateBalance(pkt.balance());
            else if (mc.screen instanceof AuctionScreen a)
                a.getMenu().updateBalance(pkt.balance());
        });
    }

    public static void handleLootBoxOpen(LootBoxOpenPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            boolean isItemBox = "poke_ball".equals(pkt.chestType())
                             || "create_bronze".equals(pkt.chestType())
                             || "create_gold".equals(pkt.chestType());
            if (isItemBox) {
                if (mc.screen instanceof ItemBoxScreen screen) screen.onOpen(pkt.keyCount());
                else mc.setScreen(new ItemBoxScreen(pkt.chestType(), pkt.keyCount()));
            } else {
                if (mc.screen instanceof LootBoxScreen screen) screen.onOpen(pkt.keyCount());
                else mc.setScreen(new LootBoxScreen(pkt.chestType(), pkt.keyCount()));
            }
        });
    }

    public static void handleLootBoxResult(LootBoxResultPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof LootBoxScreen screen) screen.onResult(pkt);
        });
    }

    public static void handleItemBoxResult(ItemBoxResultPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof ItemBoxScreen screen) screen.onResult(pkt);
        });
    }

    public static void handleMenuSync(MenuSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ClientTracks.update(pkt.tracks());
            Minecraft.getInstance().setScreen(new MenuScreen(pkt));
        });
    }

    public static void handleXpTable(XpTablePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new XpTableScreen(pkt)));
    }

    public static void handlePassSync(PassSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ClientTracks.update(pkt.tracks());
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof PassScreen screen) screen.onSync(pkt);
            else if (mc.screen instanceof MenuScreen menu && !pkt.open()) menu.onPassSync(pkt.tracks());
            else if (pkt.open()) mc.setScreen(new PassScreen(pkt));
        });
    }

    public static void handleWarpSync(WarpSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new WarpScreen(pkt.warps())));
    }

    public static void handleStatsSync(StatsSyncPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new StatsScreen(pkt)));
    }

    public static void handleIslandOpen(IslandOpenPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new IslandScreen()));
    }

    public static void handleIslandUpgrade(IslandUpgradeDataPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new IslandUpgradeScreen(pkt)));
    }

    public static void handleIslandPerms(IslandPermsDataPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof IslandPermsScreen screen) {
                screen.onSync(pkt);
            } else {
                mc.setScreen(new IslandPermsScreen(pkt));
            }
        });
    }

    public static void handleIslandPlayerPerms(IslandPlayerPermsPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new IslandPlayerPermsScreen(pkt)));
    }

    public static void handleIslandPlayers(IslandPlayersPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new IslandPlayersScreen(pkt.names())));
    }

    public static void handleIslandBank(IslandBankDataPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.screen instanceof IslandBankScreen screen) screen.onSync(pkt);
            else mc.setScreen(new IslandBankScreen(pkt));
        });
    }

    public static void handleLegtimerStatus(fr.creatmon.shop.network.LegtimerStatusPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new LegtimerStatusScreen(pkt)));
    }

}

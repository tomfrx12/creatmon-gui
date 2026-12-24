package fr.creatmon.shop.network;

import fr.creatmon.shop.CreatmonShop;
import fr.creatmon.shop.island.IslandEvents;
import fr.creatmon.shop.network.IslandBankActionPacket;
import fr.creatmon.shop.network.IslandBankDataPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class ModPackets {

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        // Shop
        registrar.playToServer(BuyItemPacket.TYPE,  BuyItemPacket.CODEC,  BuyItemPacket::handle);
        registrar.playToServer(SellItemPacket.TYPE, SellItemPacket.CODEC, SellItemPacket::handle);
        // Auction House — client → server
        registrar.playToServer(AHBuyPacket.TYPE,    AHBuyPacket.CODEC,    AHBuyPacket::handle);
        registrar.playToServer(AHListPacket.TYPE,   AHListPacket.CODEC,   AHListPacket::handle);
        registrar.playToServer(AHCancelPacket.TYPE, AHCancelPacket.CODEC, AHCancelPacket::handle);
        registrar.playToServer(AHClaimPacket.TYPE,  AHClaimPacket.CODEC,  AHClaimPacket::handle);
        // Auction House — server → client
        registrar.playToClient(AHSyncPacket.TYPE,   AHSyncPacket.CODEC,   clientHandler("handleAHSync",        AHSyncPacket.class));
        // Tableau de chasse — server → client
        registrar.playToClient(ChaseSyncPacket.TYPE,   ChaseSyncPacket.CODEC,   clientHandler("handleChaseSync",  ChaseSyncPacket.class));
        // Atelier Create — server → client
        registrar.playToClient(CraftSyncPacket.TYPE,   CraftSyncPacket.CODEC,   clientHandler("handleCraftSync",  CraftSyncPacket.class));
        // Balance HUD — server → client
        registrar.playToClient(BalanceSyncPacket.TYPE, BalanceSyncPacket.CODEC, clientHandler("handleBalanceSync", BalanceSyncPacket.class));
        // LootBox — server → client
        registrar.playToClient(LootBoxOpenPacket.TYPE,    LootBoxOpenPacket.CODEC,    clientHandler("handleLootBoxOpen",   LootBoxOpenPacket.class));
        registrar.playToClient(LootBoxResultPacket.TYPE,  LootBoxResultPacket.CODEC,  clientHandler("handleLootBoxResult", LootBoxResultPacket.class));
        registrar.playToClient(ItemBoxResultPacket.TYPE,  ItemBoxResultPacket.CODEC,  clientHandler("handleItemBoxResult", ItemBoxResultPacket.class));
        // Menu joueur
        registrar.playToClient(MenuSyncPacket.TYPE, MenuSyncPacket.CODEC, clientHandler("handleMenuSync", MenuSyncPacket.class));
        // Tableau des valeurs d XP
        registrar.playToServer(XpTableRequestPacket.TYPE, XpTableRequestPacket.CODEC, XpTableRequestPacket::handle);
        registrar.playToClient(XpTablePacket.TYPE,        XpTablePacket.CODEC,        clientHandler("handleXpTable",  XpTablePacket.class));
        // Pass de progression
        registrar.playToClient(PassSyncPacket.TYPE,  PassSyncPacket.CODEC,  clientHandler("handlePassSync",  PassSyncPacket.class));
        registrar.playToServer(PassClaimPacket.TYPE, PassClaimPacket.CODEC, PassClaimPacket::handle);
        // LootBox — client → server
        registrar.playToServer(LootBoxClaimPacket.TYPE,   LootBoxClaimPacket.CODEC,   LootBoxClaimPacket::handle);
        // Warps
        registrar.playToClient(WarpSyncPacket.TYPE,       WarpSyncPacket.CODEC,       clientHandler("handleWarpSync",  WarpSyncPacket.class));
        registrar.playToServer(WarpTeleportPacket.TYPE,   WarpTeleportPacket.CODEC,   WarpTeleportPacket::handle);
        // Stats joueur
        registrar.playToClient(StatsSyncPacket.TYPE,      StatsSyncPacket.CODEC,      clientHandler("handleStatsSync",      StatsSyncPacket.class));
        // Legtimer status GUI
        registrar.playToClient(LegtimerStatusPacket.TYPE, LegtimerStatusPacket.CODEC, clientHandler("handleLegtimerStatus", LegtimerStatusPacket.class));
        // Demande de resync depuis le client (ouverture menu pause, etc.)
        registrar.playToServer(SyncRequestPacket.TYPE, SyncRequestPacket.CODEC, SyncRequestPacket::handle);
        // Menu île — server → client
        registrar.playToClient(IslandOpenPacket.TYPE,        IslandOpenPacket.CODEC,        clientHandler("handleIslandOpen",    IslandOpenPacket.class));
        registrar.playToClient(IslandUpgradeDataPacket.TYPE, IslandUpgradeDataPacket.CODEC, clientHandler("handleIslandUpgrade", IslandUpgradeDataPacket.class));
        registrar.playToClient(IslandPermsDataPacket.TYPE,   IslandPermsDataPacket.CODEC,   clientHandler("handleIslandPerms",   IslandPermsDataPacket.class));
        registrar.playToClient(IslandPlayersPacket.TYPE,     IslandPlayersPacket.CODEC,     clientHandler("handleIslandPlayers", IslandPlayersPacket.class));
        // Menu île — client → server
        registrar.playToServer(IslandUpgradeActionPacket.TYPE,     IslandUpgradeActionPacket.CODEC,     IslandEvents::handleUpgradeAction);
        registrar.playToServer(IslandPermsTogglePacket.TYPE,        IslandPermsTogglePacket.CODEC,        IslandEvents::handlePermToggle);
        registrar.playToServer(IslandPlayerPermsRequestPacket.TYPE, IslandPlayerPermsRequestPacket.CODEC, IslandEvents::handlePlayerPermsRequest);
        registrar.playToServer(IslandPlayerPermsTogglePacket.TYPE,  IslandPlayerPermsTogglePacket.CODEC,  IslandEvents::handlePlayerRoleToggle);
        registrar.playToClient(IslandPlayerPermsPacket.TYPE,        IslandPlayerPermsPacket.CODEC,        clientHandler("handleIslandPlayerPerms", IslandPlayerPermsPacket.class));
        // Banque de l'île
        registrar.playToClient(IslandBankDataPacket.TYPE,   IslandBankDataPacket.CODEC,   clientHandler("handleIslandBank", IslandBankDataPacket.class));
        registrar.playToServer(IslandBankActionPacket.TYPE, IslandBankActionPacket.CODEC, IslandBankActionPacket::handle);
    }

    // Crée un handler client via réflexion : le nom de classe est une String,
    // donc aucune référence compile-time à ClientPacketHandlers dans le bytecode de ModPackets.
    // La classe n'est chargée qu'à l'appel (côté client), jamais à l'enregistrement.
    private static <T extends CustomPacketPayload> IPayloadHandler<T> clientHandler(String method, Class<T> type) {
        return (pkt, ctx) -> {
            try {
                Class.forName("fr.creatmon.shop.client.ClientPacketHandlers")
                     .getMethod(method, type, IPayloadContext.class)
                     .invoke(null, pkt, ctx);
            } catch (Exception e) {
                throw new RuntimeException("clientHandler " + method, e);
            }
        };
    }
}

package fr.creatmon.shop.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class BalanceUtils {

    public static void sendSync(ServerPlayer player) {
        var data = player.getPersistentData();
        int    bal         = data.getInt("cinet_balance");
        int    caught      = data.getInt("caught_pokemon");
        String islandOwner = data.getString("island_owner");
        int    islandLevel = data.getInt("island_level");
        int    islandSize  = data.getInt("island_size");
        PacketDistributor.sendToPlayer(player, new BalanceSyncPacket(bal, caught, islandOwner, islandLevel, islandSize));
    }
}

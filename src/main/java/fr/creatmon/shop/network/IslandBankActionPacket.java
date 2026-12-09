package fr.creatmon.shop.network;

import fr.creatmon.shop.island.IslandDataStore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record IslandBankActionPacket(boolean isDeposit, int amount)
        implements CustomPacketPayload {

    public static final Type<IslandBankActionPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_bank_action"));

    public static final StreamCodec<FriendlyByteBuf, IslandBankActionPacket> CODEC =
        StreamCodec.of(IslandBankActionPacket::encode, IslandBankActionPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandBankActionPacket pkt) {
        buf.writeBoolean(pkt.isDeposit());
        buf.writeVarInt(pkt.amount());
    }

    private static IslandBankActionPacket decode(FriendlyByteBuf buf) {
        return new IslandBankActionPacket(buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(IslandBankActionPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            String owner = player.getPersistentData().getString("island_owner");
            if (owner.isEmpty()) return;

            IslandDataStore store = IslandDataStore.get(player.getServer());
            var disp = player.getServer().getCommands().getDispatcher();
            var src  = player.getServer().createCommandSourceStack().withPermission(4);
            String playerName = player.getName().getString();

            if (pkt.isDeposit()) {
                int personal = player.getPersistentData().getInt("cinet_balance");
                int amount   = Math.max(0, Math.min(pkt.amount(), personal));
                if (amount <= 0) return;
                try { disp.execute("balance set " + playerName + " " + (personal - amount), src); } catch (Exception ignored) {}
                store.setBankBalance(owner, store.getBankBalance(owner) + amount);
            } else {
                int bank   = store.getBankBalance(owner);
                int amount = Math.max(0, Math.min(pkt.amount(), bank));
                if (amount <= 0) return;
                store.setBankBalance(owner, bank - amount);
                try { disp.execute("balance give " + playerName + " " + amount, src); } catch (Exception ignored) {}
            }

            int personal = player.getPersistentData().getInt("cinet_balance");
            int bank     = store.getBankBalance(owner);
            boolean isOwner = owner.equals(playerName);
            PacketDistributor.sendToPlayer(player, new IslandBankDataPacket(personal, bank, isOwner));
        });
    }
}

package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandBankDataPacket(int personalBalance, int bankBalance, boolean isOwner)
        implements CustomPacketPayload {

    public static final Type<IslandBankDataPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_bank_data"));

    public static final StreamCodec<FriendlyByteBuf, IslandBankDataPacket> CODEC =
        StreamCodec.of(IslandBankDataPacket::encode, IslandBankDataPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandBankDataPacket pkt) {
        buf.writeVarInt(pkt.personalBalance());
        buf.writeVarInt(pkt.bankBalance());
        buf.writeBoolean(pkt.isOwner());
    }

    private static IslandBankDataPacket decode(FriendlyByteBuf buf) {
        return new IslandBankDataPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }
}

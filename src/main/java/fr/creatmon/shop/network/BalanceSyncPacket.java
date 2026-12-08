package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BalanceSyncPacket(int balance, int caughtPokemon, String islandOwner,
                                int islandLevel, int islandSize) implements CustomPacketPayload {

    public static final Type<BalanceSyncPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "balance_sync"));

    public static final StreamCodec<FriendlyByteBuf, BalanceSyncPacket> CODEC =
        StreamCodec.of(
            (buf, pkt) -> {
                buf.writeInt(pkt.balance());
                buf.writeVarInt(pkt.caughtPokemon());
                buf.writeUtf(pkt.islandOwner());
                buf.writeVarInt(pkt.islandLevel());
                buf.writeVarInt(pkt.islandSize());
            },
            buf -> new BalanceSyncPacket(buf.readInt(), buf.readVarInt(), buf.readUtf(),
                                         buf.readVarInt(), buf.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

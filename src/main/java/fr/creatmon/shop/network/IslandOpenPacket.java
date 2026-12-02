package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandOpenPacket() implements CustomPacketPayload {

    public static final Type<IslandOpenPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_open"));

    public static final StreamCodec<FriendlyByteBuf, IslandOpenPacket> CODEC =
        StreamCodec.of((buf, pkt) -> {}, buf -> new IslandOpenPacket());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

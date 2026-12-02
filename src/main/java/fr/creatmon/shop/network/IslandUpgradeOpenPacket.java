package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandUpgradeOpenPacket() implements CustomPacketPayload {

    public static final Type<IslandUpgradeOpenPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_upgrade_open"));

    public static final StreamCodec<FriendlyByteBuf, IslandUpgradeOpenPacket> CODEC =
        StreamCodec.of((buf, pkt) -> {}, buf -> new IslandUpgradeOpenPacket());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

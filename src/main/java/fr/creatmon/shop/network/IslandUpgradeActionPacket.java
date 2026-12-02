package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandUpgradeActionPacket(String upgradeId) implements CustomPacketPayload {

    public static final Type<IslandUpgradeActionPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_upgrade_action"));

    public static final StreamCodec<FriendlyByteBuf, IslandUpgradeActionPacket> CODEC =
        StreamCodec.of((buf, pkt) -> buf.writeUtf(pkt.upgradeId()), buf -> new IslandUpgradeActionPacket(buf.readUtf()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

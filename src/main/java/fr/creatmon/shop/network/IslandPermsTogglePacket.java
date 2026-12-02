package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandPermsTogglePacket(String permId, String roleId, boolean newValue) implements CustomPacketPayload {

    public static final Type<IslandPermsTogglePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_perms_toggle"));

    public static final StreamCodec<FriendlyByteBuf, IslandPermsTogglePacket> CODEC = StreamCodec.of(
        (buf, pkt) -> { buf.writeUtf(pkt.permId()); buf.writeUtf(pkt.roleId()); buf.writeBoolean(pkt.newValue()); },
        buf -> new IslandPermsTogglePacket(buf.readUtf(), buf.readUtf(), buf.readBoolean()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandPlayerPermsTogglePacket(String playerName, int newRole) implements CustomPacketPayload {

    public static final Type<IslandPlayerPermsTogglePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_player_perms_toggle"));

    public static final StreamCodec<FriendlyByteBuf, IslandPlayerPermsTogglePacket> CODEC = StreamCodec.of(
        (buf, pkt) -> { buf.writeUtf(pkt.playerName()); buf.writeVarInt(pkt.newRole()); },
        buf -> new IslandPlayerPermsTogglePacket(buf.readUtf(), buf.readVarInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

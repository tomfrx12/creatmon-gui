package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

// Kept for packet registration compatibility. No longer actively used — IslandPermsScreen handles roles.
public record IslandPlayerPermsPacket(String playerName) implements CustomPacketPayload {

    public static final Type<IslandPlayerPermsPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_player_perms"));

    public static final StreamCodec<FriendlyByteBuf, IslandPlayerPermsPacket> CODEC =
        StreamCodec.of((buf, pkt) -> buf.writeUtf(pkt.playerName()), buf -> new IslandPlayerPermsPacket(buf.readUtf()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

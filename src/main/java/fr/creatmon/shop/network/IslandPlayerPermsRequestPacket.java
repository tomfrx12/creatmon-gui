package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record IslandPlayerPermsRequestPacket(String playerName) implements CustomPacketPayload {

    public static final Type<IslandPlayerPermsRequestPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_player_perms_req"));

    public static final StreamCodec<FriendlyByteBuf, IslandPlayerPermsRequestPacket> CODEC =
        StreamCodec.of((buf, pkt) -> buf.writeUtf(pkt.playerName()), buf -> new IslandPlayerPermsRequestPacket(buf.readUtf()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}

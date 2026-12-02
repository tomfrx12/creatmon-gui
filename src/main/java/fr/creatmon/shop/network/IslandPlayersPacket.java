package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record IslandPlayersPacket(List<String> names) implements CustomPacketPayload {

    public static final Type<IslandPlayersPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_players"));

    public static final StreamCodec<FriendlyByteBuf, IslandPlayersPacket> CODEC =
        StreamCodec.of(IslandPlayersPacket::encode, IslandPlayersPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandPlayersPacket pkt) {
        buf.writeVarInt(pkt.names().size());
        for (String name : pkt.names()) buf.writeUtf(name);
    }

    private static IslandPlayersPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<String> names = new ArrayList<>(n);
        for (int i = 0; i < n; i++) names.add(buf.readUtf());
        return new IslandPlayersPacket(names);
    }
}

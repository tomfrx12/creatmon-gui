package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record IslandPlayerPermsPacket(String playerName, List<String> allPlayers,
                                      List<IslandPermsDataPacket.PermEntry> perms)
    implements CustomPacketPayload {

    public static final Type<IslandPlayerPermsPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_player_perms"));

    public static final StreamCodec<FriendlyByteBuf, IslandPlayerPermsPacket> CODEC =
        StreamCodec.of(IslandPlayerPermsPacket::encode, IslandPlayerPermsPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandPlayerPermsPacket pkt) {
        buf.writeUtf(pkt.playerName());
        buf.writeVarInt(pkt.allPlayers().size());
        for (String s : pkt.allPlayers()) buf.writeUtf(s);
        buf.writeVarInt(pkt.perms().size());
        for (var e : pkt.perms()) {
            buf.writeUtf(e.id());
            buf.writeUtf(e.name());
            buf.writeBoolean(e.visitorHas());
            buf.writeBoolean(e.memberHas());
        }
    }

    private static IslandPlayerPermsPacket decode(FriendlyByteBuf buf) {
        String playerName = buf.readUtf();
        int np = buf.readVarInt();
        List<String> players = new ArrayList<>(np);
        for (int i = 0; i < np; i++) players.add(buf.readUtf());
        int ne = buf.readVarInt();
        List<IslandPermsDataPacket.PermEntry> perms = new ArrayList<>(ne);
        for (int i = 0; i < ne; i++)
            perms.add(new IslandPermsDataPacket.PermEntry(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readBoolean()));
        return new IslandPlayerPermsPacket(playerName, players, perms);
    }
}

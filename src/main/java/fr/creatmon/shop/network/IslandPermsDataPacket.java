package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Envoyé par le serveur quand le joueur ouvre /is perms.
 * Contient la liste des joueurs dont on peut modifier les permissions,
 * plus les entrées de permissions disponibles (mêmes pour tous).
 */
public record IslandPermsDataPacket(List<String> playerNames,
                                    List<PermEntry> permDefs) implements CustomPacketPayload {

    public record PermEntry(String id, String name, boolean visitorHas, boolean memberHas) {}

    public static final Type<IslandPermsDataPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_perms_data"));

    public static final StreamCodec<FriendlyByteBuf, IslandPermsDataPacket> CODEC =
        StreamCodec.of(IslandPermsDataPacket::encode, IslandPermsDataPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandPermsDataPacket pkt) {
        buf.writeVarInt(pkt.playerNames().size());
        for (String s : pkt.playerNames()) buf.writeUtf(s);
        buf.writeVarInt(pkt.permDefs().size());
        for (PermEntry e : pkt.permDefs()) {
            buf.writeUtf(e.id());
            buf.writeUtf(e.name());
            buf.writeBoolean(e.visitorHas());
            buf.writeBoolean(e.memberHas());
        }
    }

    private static IslandPermsDataPacket decode(FriendlyByteBuf buf) {
        int np = buf.readVarInt();
        List<String> names = new ArrayList<>(np);
        for (int i = 0; i < np; i++) names.add(buf.readUtf());
        int ne = buf.readVarInt();
        List<PermEntry> defs = new ArrayList<>(ne);
        for (int i = 0; i < ne; i++)
            defs.add(new PermEntry(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readBoolean()));
        return new IslandPermsDataPacket(names, defs);
    }
}

package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record IslandPermsDataPacket(
    boolean isOwner,
    List<PermEntry> perms,
    List<MemberEntry> members
) implements CustomPacketPayload {

    public record PermEntry(String id, String name, int minRole) {}
    public record MemberEntry(String name, int role) {}

    public static final Type<IslandPermsDataPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_perms_data"));

    public static final StreamCodec<FriendlyByteBuf, IslandPermsDataPacket> CODEC =
        StreamCodec.of(IslandPermsDataPacket::encode, IslandPermsDataPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandPermsDataPacket pkt) {
        buf.writeBoolean(pkt.isOwner());
        buf.writeVarInt(pkt.perms().size());
        for (PermEntry e : pkt.perms()) {
            buf.writeUtf(e.id());
            buf.writeUtf(e.name());
            buf.writeVarInt(e.minRole());
        }
        buf.writeVarInt(pkt.members().size());
        for (MemberEntry m : pkt.members()) {
            buf.writeUtf(m.name());
            buf.writeVarInt(m.role());
        }
    }

    private static IslandPermsDataPacket decode(FriendlyByteBuf buf) {
        boolean isOwner = buf.readBoolean();
        int np = buf.readVarInt();
        List<PermEntry> perms = new ArrayList<>(np);
        for (int i = 0; i < np; i++)
            perms.add(new PermEntry(buf.readUtf(), buf.readUtf(), buf.readVarInt()));
        int nm = buf.readVarInt();
        List<MemberEntry> members = new ArrayList<>(nm);
        for (int i = 0; i < nm; i++)
            members.add(new MemberEntry(buf.readUtf(), buf.readVarInt()));
        return new IslandPermsDataPacket(isOwner, perms, members);
    }
}

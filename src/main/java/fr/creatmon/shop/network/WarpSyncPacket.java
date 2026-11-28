package fr.creatmon.shop.network;

import fr.creatmon.shop.warp.WarpEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;

public record WarpSyncPacket(List<WarpEntry> warps) implements CustomPacketPayload {

    public static final Type<WarpSyncPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "warp_sync"));

    public static final StreamCodec<FriendlyByteBuf, WarpSyncPacket> CODEC =
        StreamCodec.of(WarpSyncPacket::encode, WarpSyncPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, WarpSyncPacket pkt) {
        buf.writeVarInt(pkt.warps().size());
        for (WarpEntry e : pkt.warps()) {
            buf.writeUtf(e.ownerName());
            buf.writeUtf(e.ownerUuid());
            buf.writeUtf(e.dimension());
            buf.writeDouble(e.x());
            buf.writeDouble(e.y());
            buf.writeDouble(e.z());
        }
    }

    private static WarpSyncPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<WarpEntry> warps = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            warps.add(new WarpEntry(
                buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readDouble(), buf.readDouble(), buf.readDouble()
            ));
        }
        return new WarpSyncPacket(warps);
    }

}

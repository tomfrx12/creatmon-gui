package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record StatsSyncPacket(
    int balance,
    long playSeconds,
    int deaths,
    int mobKills,
    int playerKills,
    long walkMeters,
    List<PassSyncPacket.TrackState> tracks,
    long nextSpawnEpochMs,
    String legStatus
) implements CustomPacketPayload {

    public static final Type<StatsSyncPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "stats_sync"));

    public static final StreamCodec<FriendlyByteBuf, StatsSyncPacket> CODEC =
        StreamCodec.of(StatsSyncPacket::encode, StatsSyncPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, StatsSyncPacket p) {
        buf.writeVarInt(p.balance());
        buf.writeVarLong(p.playSeconds());
        buf.writeVarInt(p.deaths());
        buf.writeVarInt(p.mobKills());
        buf.writeVarInt(p.playerKills());
        buf.writeVarLong(p.walkMeters());
        PassSyncPacket.writeTracks(buf, p.tracks());
        buf.writeVarLong(p.nextSpawnEpochMs());
        buf.writeUtf(p.legStatus());
    }

    private static StatsSyncPacket decode(FriendlyByteBuf buf) {
        return new StatsSyncPacket(
            buf.readVarInt(), buf.readVarLong(),
            buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarLong(),
            PassSyncPacket.readTracks(buf),
            buf.readVarLong(),
            buf.readUtf()
        );
    }

}

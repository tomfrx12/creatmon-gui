package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record LegtimerStatusPacket(
    boolean enabled,
    String resourceDimension,
    long nextSpawnEpochMs,
    double spawnChancePercent,
    int maxSpawnsPerHour,
    int spawnsThisHour,
    int cooldownMinutes,
    int afkThresholdMinutes,
    List<PlayerStatus> players
) implements CustomPacketPayload {

    public record PlayerStatus(String name, String status) {}

    public static final Type<LegtimerStatusPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "legtimer_status"));

    public static final StreamCodec<FriendlyByteBuf, LegtimerStatusPacket> CODEC =
        StreamCodec.of(LegtimerStatusPacket::encode, LegtimerStatusPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, LegtimerStatusPacket p) {
        buf.writeBoolean(p.enabled());
        buf.writeUtf(p.resourceDimension());
        buf.writeVarLong(p.nextSpawnEpochMs());
        buf.writeDouble(p.spawnChancePercent());
        buf.writeVarInt(p.maxSpawnsPerHour());
        buf.writeVarInt(p.spawnsThisHour());
        buf.writeVarInt(p.cooldownMinutes());
        buf.writeVarInt(p.afkThresholdMinutes());
        buf.writeVarInt(p.players().size());
        for (PlayerStatus ps : p.players()) {
            buf.writeUtf(ps.name());
            buf.writeUtf(ps.status());
        }
    }

    private static LegtimerStatusPacket decode(FriendlyByteBuf buf) {
        boolean enabled       = buf.readBoolean();
        String dim            = buf.readUtf();
        long nextSpawn        = buf.readVarLong();
        double chance         = buf.readDouble();
        int maxPerHour        = buf.readVarInt();
        int spawnsThisHour    = buf.readVarInt();
        int cooldown          = buf.readVarInt();
        int afk               = buf.readVarInt();
        int count             = buf.readVarInt();
        List<PlayerStatus> players = new ArrayList<>(count);
        for (int i = 0; i < count; i++) players.add(new PlayerStatus(buf.readUtf(), buf.readUtf()));
        return new LegtimerStatusPacket(enabled, dim, nextSpawn, chance, maxPerHour, spawnsThisHour, cooldown, afk, players);
    }
}

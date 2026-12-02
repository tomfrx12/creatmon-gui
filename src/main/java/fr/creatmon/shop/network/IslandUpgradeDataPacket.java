package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record IslandUpgradeDataPacket(int balance, List<UpgradeEntry> upgrades) implements CustomPacketPayload {

    public record UpgradeEntry(String id, String name, String iconId,
                               int currentLevel, int maxLevel, int cost, boolean canAfford) {}

    public static final Type<IslandUpgradeDataPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "island_upgrade_data"));

    public static final StreamCodec<FriendlyByteBuf, IslandUpgradeDataPacket> CODEC =
        StreamCodec.of(IslandUpgradeDataPacket::encode, IslandUpgradeDataPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, IslandUpgradeDataPacket pkt) {
        buf.writeVarInt(pkt.balance());
        buf.writeVarInt(pkt.upgrades().size());
        for (UpgradeEntry e : pkt.upgrades()) {
            buf.writeUtf(e.id());
            buf.writeUtf(e.name());
            buf.writeUtf(e.iconId());
            buf.writeVarInt(e.currentLevel());
            buf.writeVarInt(e.maxLevel());
            buf.writeVarInt(e.cost());
            buf.writeBoolean(e.canAfford());
        }
    }

    private static IslandUpgradeDataPacket decode(FriendlyByteBuf buf) {
        int balance = buf.readVarInt();
        int n = buf.readVarInt();
        List<UpgradeEntry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new UpgradeEntry(
                buf.readUtf(), buf.readUtf(), buf.readUtf(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
        }
        return new IslandUpgradeDataPacket(balance, list);
    }
}

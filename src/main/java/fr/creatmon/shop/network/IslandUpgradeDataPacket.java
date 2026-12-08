package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record IslandUpgradeDataPacket(int balance, List<UpgradeEntry> upgrades) implements CustomPacketPayload {

    public record UpgradeEntry(String id, String name, String iconId,
                               int currentLevel, int maxLevel, int cost, boolean canAfford, int[] costs, int[] sizes) {}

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
            buf.writeVarInt(e.costs().length);
            for (int c : e.costs()) buf.writeVarInt(c);
            buf.writeVarInt(e.sizes().length);
            for (int s : e.sizes()) buf.writeVarInt(s);
        }
    }

    private static IslandUpgradeDataPacket decode(FriendlyByteBuf buf) {
        int balance = buf.readVarInt();
        int n = buf.readVarInt();
        List<UpgradeEntry> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String id = buf.readUtf(), name = buf.readUtf(), icon = buf.readUtf();
            int curLvl = buf.readVarInt(), maxLvl = buf.readVarInt(), cost = buf.readVarInt();
            boolean canAfford = buf.readBoolean();
            int[] costs = new int[buf.readVarInt()];
            for (int j = 0; j < costs.length; j++) costs[j] = buf.readVarInt();
            int[] sizes = new int[buf.readVarInt()];
            for (int j = 0; j < sizes.length; j++) sizes[j] = buf.readVarInt();
            list.add(new UpgradeEntry(id, name, icon, curLvl, maxLvl, cost, canAfford, costs, sizes));
        }
        return new IslandUpgradeDataPacket(balance, list);
    }
}

package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record LootBoxOpenPacket(String chestType, int keyCount) implements CustomPacketPayload {

    public static final Type<LootBoxOpenPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "lootbox_open"));

    public static final StreamCodec<FriendlyByteBuf, LootBoxOpenPacket> CODEC =
        StreamCodec.of(LootBoxOpenPacket::encode, LootBoxOpenPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, LootBoxOpenPacket pkt) {
        buf.writeUtf(pkt.chestType());
        buf.writeInt(pkt.keyCount());
    }

    private static LootBoxOpenPacket decode(FriendlyByteBuf buf) {
        return new LootBoxOpenPacket(buf.readUtf(), buf.readInt());
    }

}

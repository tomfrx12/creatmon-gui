package fr.creatmon.shop.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class SyncRequestPacket implements CustomPacketPayload {

    public static final SyncRequestPacket INSTANCE = new SyncRequestPacket();
    public static final Type<SyncRequestPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "sync_request"));
    public static final StreamCodec<FriendlyByteBuf, SyncRequestPacket> CODEC =
        StreamCodec.of((buf, pkt) -> {}, buf -> INSTANCE);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(SyncRequestPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            BalanceUtils.sendSync(player);
            fr.creatmon.shop.pass.PassEvents.sendSync(player, false, null);
        });
    }
}

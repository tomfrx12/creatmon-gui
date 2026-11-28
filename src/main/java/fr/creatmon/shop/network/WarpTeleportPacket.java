package fr.creatmon.shop.network;

import fr.creatmon.shop.warp.WarpEntry;
import fr.creatmon.shop.warp.WarpStore;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WarpTeleportPacket(String ownerUuid) implements CustomPacketPayload {

    public static final Type<WarpTeleportPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath("creatmon_gui", "warp_teleport"));

    public static final StreamCodec<FriendlyByteBuf, WarpTeleportPacket> CODEC =
        StreamCodec.of(WarpTeleportPacket::encode, WarpTeleportPacket::decode);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    private static void encode(FriendlyByteBuf buf, WarpTeleportPacket pkt) { buf.writeUtf(pkt.ownerUuid()); }
    private static WarpTeleportPacket decode(FriendlyByteBuf buf) { return new WarpTeleportPacket(buf.readUtf()); }

    public static void handle(WarpTeleportPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            WarpEntry entry = WarpStore.get(player.server).getAll().stream()
                .filter(e -> e.ownerUuid().equals(pkt.ownerUuid()))
                .findFirst().orElse(null);
            if (entry == null) {
                player.sendSystemMessage(Component.literal("§cCe warp n'existe plus."));
                return;
            }
            ResourceLocation dimLoc = ResourceLocation.tryParse(entry.dimension());
            if (dimLoc == null) { player.sendSystemMessage(Component.literal("§cDimension invalide.")); return; }
            ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc));
            if (level == null) { player.sendSystemMessage(Component.literal("§cDimension introuvable.")); return; }
            player.teleportTo(level, entry.x(), entry.y(), entry.z(), player.getYRot(), player.getXRot());
        });
    }
}

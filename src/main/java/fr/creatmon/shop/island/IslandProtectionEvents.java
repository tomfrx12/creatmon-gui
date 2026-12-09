package fr.creatmon.shop.island;

import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.CreatmonShop;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = CreatmonShop.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class IslandProtectionEvents {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!needsCheck(player)) return;
        if (!checkPerm(player, IslandPerm.CASSER)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!needsCheck(player)) return;
        if (!checkPerm(player, IslandPerm.CONSTRUIRE)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!needsCheck(player)) return;
        var blockEntity = player.serverLevel().getBlockEntity(event.getHitVec().getBlockPos());
        IslandPerm perm = (blockEntity instanceof Container) ? IslandPerm.COFFRES : IslandPerm.UTILISATION;
        if (!checkPerm(player, perm)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityAttack(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getEntity() instanceof Player) return;
        if (!needsCheck(player)) return;
        if (!checkPerm(player, IslandPerm.DOMMAGES_CREATURES)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!needsCheck(player)) return;
        if (!checkPerm(player, IslandPerm.RAMASSER)) event.setCanPickup(TriState.FALSE);
    }

    @SubscribeEvent
    public static void onItemDrop(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!needsCheck(player)) return;
        if (!checkPerm(player, IslandPerm.JETER)) event.setCanceled(true);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static boolean needsCheck(ServerPlayer player) {
        if (!player.level().dimension().location().toString().contains("islands")) return false;
        String owner = player.getPersistentData().getString("island_owner");
        return !owner.isEmpty() && !owner.equals(player.getName().getString());
    }

    private static boolean checkPerm(ServerPlayer player, IslandPerm perm) {
        if (AdminUtils.isAdmin(player.createCommandSourceStack())) return true;
        String ownerName = player.getPersistentData().getString("island_owner");
        if (ownerName.isEmpty()) return true;
        IslandDataStore store = IslandDataStore.get(player.getServer());
        return store.canDo(ownerName, player.getName().getString(), perm);
    }
}

package fr.creatmon.shop.island;

import fr.creatmon.shop.AdminUtils;
import fr.creatmon.shop.CreatmonShop;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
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
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Protection spawn : seaux et signes
        if (isSpawn(player) && !AdminUtils.isAdmin(player.createCommandSourceStack())) {
            var blockEntity = player.serverLevel().getBlockEntity(event.getHitVec().getBlockPos());
            var block = player.serverLevel().getBlockState(event.getHitVec().getBlockPos()).getBlock();
            var item = event.getItemStack().getItem();
            var blockId = BuiltInRegistries.BLOCK.getKey(block);
            if (blockEntity instanceof SignBlockEntity
                    || blockEntity instanceof HopperBlockEntity
                    || block instanceof AnvilBlock
                    || block instanceof DoorBlock
                    || block instanceof TrapDoorBlock
                    || block instanceof BedBlock
                    || isSpawnProtectedModBlock(blockId)
                    || item instanceof BucketItem) {
                event.setCanceled(true);
                return;
            }
        }

        // Protection île
        if (!needsCheck(player)) return;
        var blockEntity = player.serverLevel().getBlockEntity(event.getHitVec().getBlockPos());
        IslandPerm perm = (blockEntity instanceof Container) ? IslandPerm.COFFRES : IslandPerm.UTILISATION;
        if (!checkPerm(player, perm)) event.setCanceled(true);
    }

    // Seaux utilisés en l'air (pas sur un bloc précis)
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Protection spawn : seaux en l'air
        if (isSpawn(player) && !AdminUtils.isAdmin(player.createCommandSourceStack())) {
            if (event.getItemStack().getItem() instanceof BucketItem) {
                event.setCanceled(true);
                return;
            }
        }

        // Protection île : seaux en l'air
        if (!needsCheck(player)) return;
        var item = event.getItemStack().getItem();
        if (item instanceof BucketItem) {
            if (!checkPerm(player, IslandPerm.UTILISATION)) event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityAttack(LivingIncomingDamageEvent event) {
        String dim = event.getEntity().level().dimension().location().toString();

        // Pas de PvP au spawn
        if (event.getEntity() instanceof Player && event.getSource().getEntity() instanceof Player) {
            if (dim.contains("spawn")) {
                event.setCanceled(true);
                return;
            }
        }

        // Pas de dégâts de lave/feu dans le monde ressource (overworld)
        if (dim.contains("overworld")) {
            if (event.getSource().is(DamageTypes.LAVA)
                    || event.getSource().is(DamageTypes.IN_FIRE)
                    || event.getSource().is(DamageTypes.ON_FIRE)) {
                event.setCanceled(true);
                return;
            }
        }

        // Protection île : dégâts aux mobs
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

    private static boolean isSpawn(ServerPlayer player) {
        return player.level().dimension().location().toString().contains("spawn");
    }

    private static boolean isSpawnProtectedModBlock(ResourceLocation id) {
        if (id == null) return false;
        String s = id.toString();
        // Cobblemon
        if (s.equals("cobblemon:display_case")) return true;
        // Cobblefurnies (drawers ont un préfixe bois : oak_drawer, spruce_drawer, etc.)
        if (s.startsWith("cobblefurnies:") && (s.contains("drawer") || s.contains("sink")
                || s.contains("freezer") || s.contains("night_stand") || s.contains("nightstand"))) return true;
        // Mega Showdown
        if (s.contains(":pedestal")) return true;
        // Create
        if (s.equals("create:deployer") || s.equals("create:belt")) return true;
        return false;
    }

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

package net.zic.ascension.world_protection.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.api.WorldProtectionAPI;
import net.zic.ascension.world_protection.config.WorldProtectionConfig;
import net.zic.ascension.world_protection.engine.WorldProtectionEngine;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class PendingBlockProtectionEvents {
    private PendingBlockProtectionEvents() {
    }

    private static boolean protectedPosition(ServerLevel level, BlockPos pos) {
        return WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get() && WorldProtectionAPI.isTracked(level, pos);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrops(BlockDropsEvent event) {
        if (WorldProtectionAPI.isTracked(event.getLevel(), event.getPos())) {
            event.getDrops().clear();
            event.setDroppedExperience(0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && protectedPosition(level, event.getPos())) {
            event.setCanceled(true);
            event.setNotifyClient(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                if (protectedPosition(level, snapshot.getPos())) {
                    event.setCanceled(true);
                    return;
                }
            }
        } else if (protectedPosition(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && protectedPosition(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getLevel() instanceof ServerLevel level && protectedPosition(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level && WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get()
                && WorldProtectionEngine.hasTrackedPositions(level.getServer())) {
            event.getAffectedBlocks().removeIf(pos -> WorldProtectionAPI.isTracked(level, pos));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !WorldProtectionConfig.PROTECT_PENDING_BLOCKS.get()
                || !WorldProtectionEngine.hasTrackedPositions(level.getServer())) {
            return;
        }
        if (WorldProtectionAPI.isTracked(level, event.getPos())
                || WorldProtectionAPI.isTracked(level, event.getFaceOffsetPos())) {
            event.setCanceled(true);
            return;
        }
        var resolver = event.getStructureHelper();
        if (resolver == null || !resolver.resolve()) {
            return;
        }
        for (BlockPos pos : resolver.getToDestroy()) {
            if (WorldProtectionAPI.isTracked(level, pos)) {
                event.setCanceled(true);
                return;
            }
        }
        for (BlockPos pos : resolver.getToPush()) {
            if (WorldProtectionAPI.isTracked(level, pos)
                    || WorldProtectionAPI.isTracked(level, pos.relative(event.getDirection()))
                    || WorldProtectionAPI.isTracked(level, pos.relative(event.getDirection().getOpposite()))) {
                event.setCanceled(true);
                return;
            }
        }
    }
}

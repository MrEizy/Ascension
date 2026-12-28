package net.zic.ascension.common.blocks.inheritance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.zic.ascension.AscensionCraft;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public final class InheritanceSteleEvents {
    private InheritanceSteleEvents() {
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        List<BlockPos> affected = event.getAffectedBlocks();
        List<BlockPos> extra = new ArrayList<>();
        Iterator<BlockPos> iterator = affected.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof InheritanceSteleBlock)) {
                continue;
            }
            if (state.getValue(InheritanceSteleBlock.ACTIVE)) {
                iterator.remove();
            } else {
                extra.add(state.getValue(InheritanceSteleBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below());
            }
        }
        for (BlockPos pos : extra) {
            if (!affected.contains(pos)) {
                affected.add(pos);
            }
        }
    }
}

package net.zic.ascension.worldgen.dimension.inheritance;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.common.blocks.inheritance.InheritanceSteleBlock;

public final class InheritanceRewards {
    private InheritanceRewards() {
    }

    public static void claim(ServerPlayer player, BlockPos pos) {
        ServerLevel level = (ServerLevel) player.level();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof InheritanceSteleBlock)) {
            return;
        }
        BlockPos lower = state.getValue(InheritanceSteleBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lowerState = level.getBlockState(lower);
        if (!(lowerState.getBlock() instanceof InheritanceSteleBlock)) {
            return;
        }
        InheritanceStructure structure = InheritanceDimension.is(level) ? InheritanceStructures.at(lower) : null;
        if (structure == null) {
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.stele.silent"));
            return;
        }
        if (!lowerState.getValue(InheritanceSteleBlock.ACTIVE)) {
            InheritanceCompat.actionBar(player, Component.translatable("ascension.inheritance.stele.dormant"));
            return;
        }

        InheritanceSteleBlock.Kind kind = ((InheritanceSteleBlock) lowerState.getBlock()).kind();
        Identifier granted = null;
        List<String> pool = structure.pool(kind);
        if (!pool.isEmpty()) {
            InheritanceGrants.Outcome outcome = InheritanceGrants.grantAny(player, kind, pool, structure.bloodlinePurity());
            if (outcome.granted() == null) {
                InheritanceCompat.actionBar(player, outcome.failure() != null ? outcome.failure()
                        : Component.translatable("ascension.inheritance.stele.nothing_left"));
                return;
            }
            granted = outcome.granted();
        }

        MinecraftServer server = level.getServer();
        InheritanceSteleBlock.setActive(level, lower, false);
        InheritanceState.addMark(structure.id(), player.getUUID());
        InheritanceState.claim(structure.id());
        giveLoot(player, structure);
        InheritanceState.save(server);

        Component message = Component.translatable("ascension.inheritance.stele.claimed", player.getName().copy().withStyle(structure.tier().textColor)).withStyle(ChatFormatting.GRAY);
        InheritanceGates.notifyInside(server, structure.id(), message);
        if (granted != null) {
            player.sendSystemMessage(Component.translatable("ascension.inheritance.stele.received", granted.toString()).withStyle(ChatFormatting.GOLD));
        }
    }

    private static void giveLoot(ServerPlayer player, InheritanceStructure structure) {
        ServerLevel level = (ServerLevel) player.level();
        Identifier id = structure.lootTable() != null
                ? InheritanceStructures.parseId(structure.lootTable())
                : Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, structure.tier().lootTablePath());
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, id);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);
        for (ItemStack stack : table.getRandomItems(params)) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }
}
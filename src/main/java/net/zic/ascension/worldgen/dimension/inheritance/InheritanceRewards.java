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

    public record Stele(BlockPos lower, InheritanceStructure structure, InheritanceSteleBlock.Kind kind) {
    }

    public static Stele usableStele(ServerPlayer player, BlockPos pos, boolean notify) {
        ServerLevel level = (ServerLevel) player.level();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof InheritanceSteleBlock)) {
            return null;
        }
        BlockPos lower = state.getValue(InheritanceSteleBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lowerState = level.getBlockState(lower);
        if (!(lowerState.getBlock() instanceof InheritanceSteleBlock block)) {
            return null;
        }
        InheritanceStructure structure = InheritanceDimension.is(level) ? InheritanceStructures.at(lower) : null;
        if (structure == null || !lowerState.getValue(InheritanceSteleBlock.ACTIVE)) {
            if (notify) {
                InheritanceCompat.actionBar(player, Component.translatable(structure == null
                        ? "ascension.inheritance.stele.silent" : "ascension.inheritance.stele.dormant"));
            }
            return null;
        }
        return new Stele(lower, structure, block.kind());
    }

    public static void claim(ServerPlayer player, BlockPos pos) {
        Stele stele = usableStele(player, pos, true);
        if (stele == null) {
            return;
        }
        Identifier granted = null;
        List<String> pool = stele.structure().pool(stele.kind());
        if (!pool.isEmpty()) {
            InheritanceGrants.Outcome outcome = InheritanceGrants.grantAny(player, stele.kind(), pool,
                    stele.structure().bloodlinePurity());
            if (outcome.granted() == null) {
                InheritanceCompat.actionBar(player, outcome.failure() != null ? outcome.failure()
                        : Component.translatable("ascension.inheritance.stele.nothing_left"));
                return;
            }
            granted = outcome.granted();
        }
        complete(player, stele);
        if (granted != null) {
            player.sendSystemMessage(Component.translatable("ascension.inheritance.stele.received", granted.toString()).withStyle(ChatFormatting.GOLD));
        }
    }

    public static void complete(ServerPlayer player, Stele stele) {
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();
        InheritanceStructure structure = stele.structure();
        InheritanceSteleBlock.setActive(level, stele.lower(), false);
        InheritanceState.addMark(structure.id(), player.getUUID());
        InheritanceState.claim(structure.id());
        giveLoot(player, structure);
        InheritanceState.save(server);

        Component message = Component.translatable("ascension.inheritance.stele.claimed",
                player.getName().copy().withStyle(structure.tier().textColor),
                structure.displayComponent().copy().withStyle(structure.tier().textColor)).withStyle(ChatFormatting.GRAY);
        InheritanceGates.notifyInside(server, structure.id(), message);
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
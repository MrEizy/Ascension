package net.zic.ascension.impl.core.skill.castable.debug;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.datapack.TypeRegistries;
import net.zic.ascension.world_protection.api.WorldProtectionAPI;

public record WorldProtectionAoeTestAction(int radius, int restorationDelayTicks) implements SkillAction {
    private static final Identifier ID = AscensionCraft.prefix("wpe_aoe_test");

    public static final MapCodec<WorldProtectionAoeTestAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 64).optionalFieldOf("radius", 32).forGetter(WorldProtectionAoeTestAction::radius),
            Codec.intRange(1, 72000).optionalFieldOf("restoration_delay_ticks", (int) WorldProtectionAPI.DEFAULT_RESTORATION_DELAY_TICKS)
                    .forGetter(WorldProtectionAoeTestAction::restorationDelayTicks)
    ).apply(instance, WorldProtectionAoeTestAction::new));

    private static final CodecType<SkillAction> TYPE = new CodecType<>(CODEC);

    @Override
    public CodecType<SkillAction> getType() {
        return TYPE;
    }

    @Override
    public ActionSubject subject() {
        return ActionSubject.CASTER;
    }

    @Override
    public void apply(SkillActionContext context) {
        if (!(context.caster() instanceof ServerPlayer player) || !player.isCreative()) {
            if (context.caster() instanceof ServerPlayer caster) {
                caster.sendSystemMessage(Component.literal("WPE AOE Test requires Creative mode."));
            }
            return;
        }

        BlockPos center = player.blockPosition().immutable();
        Iterable<BlockPos> positions = () -> BlockPos.betweenClosedStream(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius)
        ).filter(pos -> {
            int dx = pos.getX() - center.getX();
            int dy = pos.getY() - center.getY();
            int dz = pos.getZ() - center.getZ();
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }).iterator();

        player.sendSystemMessage(Component.literal("WPE AOE Test: radius " + radius
                + ", center " + center.toShortString() + ", restoration delay " + restorationDelayTicks + " ticks."));

        WorldProtectionAPI.destroy(context.level(), context.skill(), positions, restorationDelayTicks).thenAccept(result ->
                player.sendSystemMessage(Component.literal("WPE AOE Test: " + result.status()
                        + " | processed=" + result.processed()
                        + " | modified=" + result.modified()
                        + " | extended=" + result.extended()
                        + " | unchanged=" + result.unchanged()
                        + " | protected=" + result.protectedBlocks()
                        + " | unavailable=" + result.unavailable()
                        + " | conflicts=" + result.conflicts()
                        + " | capacityRejected=" + result.capacityRejected()
                        + " | failed=" + result.failed())));
    }

    @EventBusSubscriber(modid = AscensionCraft.MOD_ID)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegister(RegisterEvent event) {
            if (event.getRegistryKey().equals(TypeRegistries.SKILL_ACTION_TYPE_REGISTRY.key())) {
                event.register(TypeRegistries.SKILL_ACTION_TYPE_REGISTRY.key(), helper -> helper.register(ID, TYPE));
            }
        }
    }
}

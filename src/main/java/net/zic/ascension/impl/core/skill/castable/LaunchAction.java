package net.zic.ascension.impl.core.skill.castable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.ascension.api.ascension.core.skill.castable.action.ActionSubject;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillAction;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;
import net.zic.ascension.api.ascension.datapack.CodecType;
import net.zic.ascension.api.ascension.value.ScaledValue;
import net.zic.ascension.impl.datapack.skill.AscensionSkillActionTypes;
import net.zic.ascension.network.PlayerOneShotAnimationPacket;

import java.util.Optional;

public record LaunchAction(ActionSubject subject, ScaledValue horizontalSpeed, ScaledValue upwardSpeed,
                           Optional<Identifier> animation) implements SkillAction {
    public static final MapCodec<LaunchAction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ActionSubject.CODEC.optionalFieldOf("subject", ActionSubject.CASTER).forGetter(LaunchAction::subject),
            ScaledValue.COMPACT_CODEC.fieldOf("horizontal_speed").forGetter(LaunchAction::horizontalSpeed),
            ScaledValue.COMPACT_CODEC.fieldOf("upward_speed").forGetter(LaunchAction::upwardSpeed),
            Identifier.CODEC.optionalFieldOf("animation").forGetter(LaunchAction::animation)
    ).apply(instance, LaunchAction::new));

    @Override
    public CodecType<SkillAction> getType() {
        return AscensionSkillActionTypes.LAUNCH.get();
    }

    @Override
    public void apply(SkillActionContext context) {
        LivingEntity mover = context.entity(subject);
        if (mover == null || !mover.isAlive() || mover.isPassenger() || mover.isSleeping() || mover.isFallFlying()) {
            return;
        }
        if (mover instanceof ServerPlayer player && (player.isSpectator() || player.getAbilities().flying)) {
            return;
        }
        double horizontal = horizontalSpeed.resolve(context.scaledValueContext());
        double upward = upwardSpeed.resolve(context.scaledValueContext());
        if (!Double.isFinite(horizontal) || !Double.isFinite(upward) || horizontal < 0.0D || upward < 0.0D
                || horizontal == 0.0D && upward == 0.0D) {
            return;
        }
        double yaw = Math.toRadians(mover.getYRot());
        Vec3 velocity = new Vec3(-Math.sin(yaw) * horizontal, upward, Math.cos(yaw) * horizontal);
        mover.setDeltaMovement(velocity);
        mover.hurtMarked = true;
        if (mover instanceof ServerPlayer player) {
            animation.ifPresent(id -> PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                    new PlayerOneShotAnimationPacket(player.getId(), player.getUUID(), id)));
        }
    }
}

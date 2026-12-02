package net.zic.ascension.impl.core.skill.castable.fx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.value.HexColorCodec;
import net.zic.ascension.api.ascension.core.skill.castable.action.SkillActionContext;

import java.util.Optional;

/**
 * Screen-space effects sent to players: colour tint / flash, vignette, camera shake, FOV punch and a vanilla post-effect chain
 * ("shader"). Rendering lives in FxScreenClient. World-space shader visuals stay on your existing `visual` /
 * `persistent_visual` actions, which can be used in the same hooks.
 */
public final class FxScreen {
    private FxScreen() {
    }

    public enum Targets implements FxEnum {
        CASTER, TARGET, TRACKING, RADIUS;
        public static final Codec<Targets> CODEC = FxEnum.codec(Targets.class);
    }

    public record Spec(Targets targets, FxNum radius, int duration, int fadeIn, int fadeOut, Optional<Integer> tint,
                       float vignette, float shake, float shakeSpeed, float fovDelta, Optional<Identifier> postEffect,
                       FxNum intensity) {
        public static final com.mojang.serialization.MapCodec<Spec> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Targets.CODEC.optionalFieldOf("targets", Targets.CASTER).forGetter(Spec::targets),
                FxNum.CODEC.optionalFieldOf("radius", FxNum.of(32.0D)).forGetter(Spec::radius),
                Codec.INT.optionalFieldOf("duration", 20).forGetter(Spec::duration),
                Codec.INT.optionalFieldOf("fade_in", 2).forGetter(Spec::fadeIn),
                Codec.INT.optionalFieldOf("fade_out", 10).forGetter(Spec::fadeOut),
                HexColorCodec.CODEC.optionalFieldOf("tint").forGetter(Spec::tint),
                Codec.FLOAT.optionalFieldOf("vignette", 0.0F).forGetter(Spec::vignette),
                Codec.FLOAT.optionalFieldOf("shake", 0.0F).forGetter(Spec::shake),
                Codec.FLOAT.optionalFieldOf("shake_speed", 1.0F).forGetter(Spec::shakeSpeed),
                Codec.FLOAT.optionalFieldOf("fov_delta", 0.0F).forGetter(Spec::fovDelta),
                Identifier.CODEC.optionalFieldOf("post_effect").forGetter(Spec::postEffect),
                FxNum.CODEC.optionalFieldOf("intensity", FxNum.of(1.0D)).forGetter(Spec::intensity)
        ).apply(i, Spec::new));

        public void send(ServerLevel level, LivingEntity caster, LivingEntity target, Vec3 position, SkillActionContext sv) {
            Payload payload = new Payload(postEffect.map(Identifier::toString), Math.max(1, duration), Math.max(0, fadeIn), Math.max(0, fadeOut),
                    tint.orElse(0), vignette, shake, shakeSpeed, fovDelta, (float) intensity.resolve(sv));
            switch (targets) {
                case CASTER -> {
                    if (caster instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, payload);
                }
                case TARGET -> {
                    if (target instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, payload);
                }
                case TRACKING -> {
                    if (caster != null) PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster, payload);
                }
                case RADIUS -> {
                    double r = Math.clamp(radius.resolve(sv), 0.0D, 256.0D);
                    for (ServerPlayer p : level.players()) {
                        if (position != null && p.position().distanceToSqr(position) <= r * r) PacketDistributor.sendToPlayer(p, payload);
                    }
                }
            }
        }
    }

    /** tint is ARGB-less RGB (0 = none). shader is an Identifier string, empty = none. */
    public record Payload(Optional<String> shader, int duration, int fadeIn, int fadeOut, int tint, float vignette, float shake,
                          float shakeSpeed, float fovDelta, float intensity) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(AscensionCraft.prefix("screen_fx"));
        public static final StreamCodec<FriendlyByteBuf, Payload> STREAM_CODEC = StreamCodec.of(Payload::write, Payload::read);

        private static void write(FriendlyByteBuf buf, Payload p) {
            buf.writeUtf(p.shader.orElse(""));
            buf.writeVarInt(p.duration);
            buf.writeVarInt(p.fadeIn);
            buf.writeVarInt(p.fadeOut);
            buf.writeInt(p.tint);
            buf.writeFloat(p.vignette);
            buf.writeFloat(p.shake);
            buf.writeFloat(p.shakeSpeed);
            buf.writeFloat(p.fovDelta);
            buf.writeFloat(p.intensity);
        }

        private static Payload read(FriendlyByteBuf buf) {
            String shader = buf.readUtf();
            return new Payload(shader.isEmpty() ? Optional.empty() : Optional.of(shader), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
        }

        public static void handle(Payload payload, IPayloadContext context) {
            context.enqueueWork(() -> FxScreenClient.receive(payload));
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
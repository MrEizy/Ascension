package net.zic.ascension.world_protection.effect;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.zic.ascension.AscensionCraft;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID)
public record RestorationEffectsPayload(Identifier dimension, boolean visuals, boolean sounds,
                                        List<Sample> samples) implements CustomPacketPayload {
    public static final int MAX_SAMPLES = 24;
    public static final Type<RestorationEffectsPayload> TYPE = new Type<>(Identifier.parse("wspe:restoration_effects"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RestorationEffectsPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeIdentifier(payload.dimension());
                buf.writeBoolean(payload.visuals());
                buf.writeBoolean(payload.sounds());
                buf.writeVarInt(payload.samples().size());
                for (Sample sample : payload.samples()) {
                    buf.writeLong(sample.position());
                    buf.writeVarInt(sample.stateId());
                }
            },
            buf -> {
                Identifier dimension = buf.readIdentifier();
                boolean visuals = buf.readBoolean();
                boolean sounds = buf.readBoolean();
                int count = buf.readVarInt();
                if (count < 0 || count > MAX_SAMPLES) {
                    throw new IllegalArgumentException("Invalid WSPE effect sample count: " + count);
                }
                List<Sample> samples = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    samples.add(new Sample(buf.readLong(), buf.readVarInt()));
                }
                return new RestorationEffectsPayload(dimension, visuals, sounds, samples);
            }
    );

    public RestorationEffectsPayload {
        samples = List.copyOf(samples);
        if (samples.size() > MAX_SAMPLES) {
            throw new IllegalArgumentException("Too many WSPE effect samples");
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC);
    }

    @Override
    public Type<RestorationEffectsPayload> type() {
        return TYPE;
    }

    public record Sample(long position, int stateId) {
    }
}

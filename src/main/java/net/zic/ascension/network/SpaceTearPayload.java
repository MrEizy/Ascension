package net.zic.ascension.network;

import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscConsole;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.client.event.SpaceTearEvents;
import net.zic.ascension.client.visual.SpaceTearClientState;

import java.util.UUID;

/** Tells a client to tear open a space tear. It stays until {@link SpaceTearClosePayload} or its duration runs out. */
public record SpaceTearPayload(
        UUID tearId,
        Identifier dimension,
        Vec3 center,
        Vec3 facing,
        Vec3 upHint,
        float radius,
        float durationSeconds
) implements CustomPacketPayload {

    public static final Type<SpaceTearPayload> TYPE = new Type<>(AscensionCraft.prefix("space_tear"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpaceTearPayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.tearId);
                buf.writeIdentifier(payload.dimension);
                writeVec3(buf, payload.center);
                writeVec3(buf, payload.facing);
                writeVec3(buf, payload.upHint);
                buf.writeFloat(payload.radius);
                buf.writeFloat(payload.durationSeconds);
            },
            buf -> new SpaceTearPayload(
                    buf.readUUID(),
                    buf.readIdentifier(),
                    readVec3(buf),
                    readVec3(buf),
                    readVec3(buf),
                    buf.readFloat(),
                    buf.readFloat()
            )
    );

    @Override
    public Type<SpaceTearPayload> type() {
        return TYPE;
    }

    public static void handle(SpaceTearPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null || !minecraft.level.dimension().identifier().equals(payload.dimension())) {
                AscConsole.warn("SpaceTear {} ignored: client level {} vs payload {}", payload.tearId(),
                        minecraft.level == null ? "none" : minecraft.level.dimension().identifier(), payload.dimension());
                return;
            }
            AscConsole.log("SpaceTear {} opened on client at {}", payload.tearId(), payload.center());
            SpaceTearClientState.get().open(payload.tearId(), payload.dimension(), payload.center(),
                    payload.facing(), payload.upHint(), payload.radius(), payload.durationSeconds());
            SpaceTearEvents.playOpenSounds(payload.center());
        });
    }

    private static void writeVec3(RegistryFriendlyByteBuf buf, Vec3 vec) {
        buf.writeDouble(vec.x);
        buf.writeDouble(vec.y);
        buf.writeDouble(vec.z);
    }

    private static Vec3 readVec3(RegistryFriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
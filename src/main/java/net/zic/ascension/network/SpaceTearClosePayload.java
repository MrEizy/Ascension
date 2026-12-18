package net.zic.ascension.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.minecraft.world.phys.Vec3;
import net.zic.ascension.client.event.SpaceTearEvents;
import net.zic.ascension.client.visual.SpaceTearClientState;

import java.util.UUID;

/** Tells a client to start closing a tear previously opened with {@link SpaceTearPayload}. */
public record SpaceTearClosePayload(UUID tearId) implements CustomPacketPayload {

    public static final Type<SpaceTearClosePayload> TYPE = new Type<>(AscensionCraft.prefix("space_tear_close"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpaceTearClosePayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUUID(payload.tearId),
            buf -> new SpaceTearClosePayload(buf.readUUID())
    );

    @Override
    public Type<SpaceTearClosePayload> type() {
        return TYPE;
    }

    public static void handle(SpaceTearClosePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Vec3 center = SpaceTearClientState.get().close(payload.tearId());
            if (center != null) {
                SpaceTearEvents.playCloseSound(center);
            }
        });
    }
}
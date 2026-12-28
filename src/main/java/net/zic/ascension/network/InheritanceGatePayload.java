package net.zic.ascension.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.client.visual.SpaceTearClientState;

import java.util.UUID;

public record InheritanceGatePayload(UUID id, String dimensionNamespace, String dimensionPath, Vec3 center, Vec3 normal,
                                     float radius, float openSeconds, float elapsedSeconds)
        implements CustomPacketPayload {
    public static final Type<InheritanceGatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "inheritance_gate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InheritanceGatePayload> CODEC =
            StreamCodec.of(InheritanceGatePayload::write, InheritanceGatePayload::read);

    private static void write(RegistryFriendlyByteBuf buf, InheritanceGatePayload payload) {
        buf.writeUUID(payload.id);
        buf.writeUtf(payload.dimensionNamespace);
        buf.writeUtf(payload.dimensionPath);
        buf.writeDouble(payload.center.x);
        buf.writeDouble(payload.center.y);
        buf.writeDouble(payload.center.z);
        buf.writeDouble(payload.normal.x);
        buf.writeDouble(payload.normal.y);
        buf.writeDouble(payload.normal.z);
        buf.writeFloat(payload.radius);
        buf.writeFloat(payload.openSeconds);
        buf.writeFloat(payload.elapsedSeconds);
    }

    private static InheritanceGatePayload read(RegistryFriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String namespace = buf.readUtf();
        String path = buf.readUtf();
        Vec3 center = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        Vec3 normal = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        return new InheritanceGatePayload(id, namespace, path, center, normal,
                buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InheritanceGatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SpaceTearClientState.get().openGate(
                payload.id, Identifier.fromNamespaceAndPath(payload.dimensionNamespace, payload.dimensionPath),
                payload.center, payload.normal, new Vec3(0.0D, 1.0D, 0.0D), payload.radius,
                payload.openSeconds, payload.elapsedSeconds, 1.0E7F));
    }
}

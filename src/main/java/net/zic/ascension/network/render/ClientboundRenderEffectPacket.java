package net.zic.ascension.network.render;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;

import java.util.ArrayList;
import java.util.List;

/** Starts (or refreshes) render effects on a client, and/or clears some by key. */
public record ClientboundRenderEffectPacket(List<RenderEffect> add, List<Identifier> clear) implements CustomPacketPayload {
    public static final Type<ClientboundRenderEffectPacket> TYPE = new Type<>(AscensionCraft.prefix("render_effect"));
    public static final StreamCodec<FriendlyByteBuf, ClientboundRenderEffectPacket> STREAM_CODEC =
            StreamCodec.of(ClientboundRenderEffectPacket::write, ClientboundRenderEffectPacket::read);

    public ClientboundRenderEffectPacket {
        add = add == null ? List.of() : List.copyOf(add);
        clear = clear == null ? List.of() : List.copyOf(clear);
    }

    public static ClientboundRenderEffectPacket of(RenderEffect... effects) {
        return new ClientboundRenderEffectPacket(List.of(effects), List.of());
    }

    public static ClientboundRenderEffectPacket clearing(Identifier... keys) {
        return new ClientboundRenderEffectPacket(List.of(), List.of(keys));
    }

    private static void write(FriendlyByteBuf buf, ClientboundRenderEffectPacket p) {
        buf.writeVarInt(p.add.size());
        p.add.forEach(e -> e.write(buf));
        buf.writeVarInt(p.clear.size());
        p.clear.forEach(k -> buf.writeUtf(k.toString()));
    }

    private static ClientboundRenderEffectPacket read(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<RenderEffect> add = new ArrayList<>(n);
        for (int i = 0; i < n; i++) add.add(RenderEffect.read(buf));
        int m = buf.readVarInt();
        List<Identifier> clear = new ArrayList<>(m);
        for (int i = 0; i < m; i++) clear.add(Identifier.parse(buf.readUtf()));
        return new ClientboundRenderEffectPacket(add, clear);
    }

    /** Client-only work is inside the lambda, so this class is safe to reference from common registration code. */
    public static void handle(ClientboundRenderEffectPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> net.zic.ascension.client.renderer.UniversalRenderer.apply(packet));
    }

    public static void sendToPlayer(ServerPlayer player, ClientboundRenderEffectPacket packet) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
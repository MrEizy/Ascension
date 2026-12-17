package net.zic.ascension.network;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.client.animation.PlayerAnimations;
import org.jspecify.annotations.NullMarked;

import java.util.UUID;

@NullMarked
public record PlayerOneShotAnimationPacket(int entityId, UUID entityUuid, Identifier animation) implements CustomPacketPayload {
    public static final Type<PlayerOneShotAnimationPacket> TYPE = new Type<>(AscensionCraft.prefix("player_one_shot_animation"));

    public static final StreamCodec<FriendlyByteBuf, PlayerOneShotAnimationPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PlayerOneShotAnimationPacket decode(FriendlyByteBuf buf) {
            return new PlayerOneShotAnimationPacket(buf.readVarInt(), UUIDUtil.STREAM_CODEC.decode(buf), buf.readIdentifier());
        }

        @Override
        public void encode(FriendlyByteBuf buf, PlayerOneShotAnimationPacket packet) {
            buf.writeVarInt(packet.entityId());
            UUIDUtil.STREAM_CODEC.encode(buf, packet.entityUuid());
            buf.writeIdentifier(packet.animation());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlayerOneShotAnimationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> PlayerAnimations.playOneShot(packet.entityId(), packet.entityUuid(), packet.animation()));
    }
}

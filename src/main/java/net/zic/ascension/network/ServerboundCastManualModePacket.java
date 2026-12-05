package net.zic.ascension.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.impl.core.skill.mode.ManualModeService;
import org.jspecify.annotations.NullMarked;

/**
 * Sent when the player clicks a switchable mode (Dao Foundation, Tempering) on a cultivation manual's open mode wheel
 * (ManualModeWheelOverlay). The server checks the manual and mode and casts the mode once (ManualModeService.castFromWheel)
 * without changing the picked mode.
 */
@NullMarked
public record ServerboundCastManualModePacket(Identifier manual, Identifier mode) implements CustomPacketPayload {
    public static final Type<ServerboundCastManualModePacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "cast_manual_mode")
    );

    public static final StreamCodec<FriendlyByteBuf, ServerboundCastManualModePacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ServerboundCastManualModePacket decode(FriendlyByteBuf buf) {
                    return new ServerboundCastManualModePacket(buf.readIdentifier(), buf.readIdentifier());
                }

                @Override
                public void encode(FriendlyByteBuf buf, ServerboundCastManualModePacket packet) {
                    buf.writeIdentifier(packet.manual());
                    buf.writeIdentifier(packet.mode());
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCastManualModePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ManualModeService.castFromWheel(player, packet.manual(), packet.mode());
            }
        });
    }
}

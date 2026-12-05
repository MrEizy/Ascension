package net.zic.ascension.network.render;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * One client-side visual drawn by the UniversalRenderer. Plain data (server builds it, a packet carries it, the client draws it).
 * The same record covers every kind; each kind reads the fields it needs and ignores the rest.
 */
public record RenderEffect(
        Identifier key, Kind kind,
        int entityId, Vec3 position, Vec3 offset,
        int durationTicks, int fadeIn, int fadeOut,
        int color, float alpha,
        float radius, float height, float width,
        float pulseSpeed, float pulseAmplitude,
        float flowSpeed, float flowStrength, int bands, int streaks,
        int expandPeriod, int expandCount,
        float waveSpeed,
        boolean throughWalls, boolean additive, boolean hemisphere,
        long[] blocks, int[] blockColors,
        int[] entityIds, boolean reveal
) {
    /**
     * WAVE: expanding shell that lights up the scene (fullscreen depth pass). BLOCK_OUTLINES: connected see-through outlines
     * around blocks, revealed by a wave. RING: flat ring on the ground: static and pulsing, or rings that start at the centre
     * and expand. DISC: filled glow on the ground. COLUMN: a cylinder wall of mist with light that flows up or down.
     * DOME: a sphere or hemisphere shell (shields, domains).
     * <p>
     * A WAVE with {@code reveal} set (Divine Sense) also outlines the listed {@code entityIds} as the wave reaches them, for as
     * long as the effect lasts, and lights up hidden things the wave passes (treasure veins, via UniversalRenderer.isWaveReaching).
     */
    public enum Kind {
        WAVE, BLOCK_OUTLINES, RING, DISC, COLUMN, DOME
    }

    public RenderEffect {
        blocks = blocks == null ? new long[0] : blocks;
        blockColors = blockColors == null ? new int[0] : blockColors;
        entityIds = entityIds == null ? new int[0] : entityIds;
        offset = offset == null ? Vec3.ZERO : offset;
        position = position == null ? Vec3.ZERO : position;
    }

    public static Identifier unique() {
        return Identifier.fromNamespaceAndPath("ascension", "render/" + UUID.randomUUID());
    }

    /** A wave from a point (Divine Sense, Tremor Sense). */
    public static RenderEffect wave(Identifier key, Vec3 center, float radius, float speed, int durationTicks, int color) {
        return new RenderEffect(key, Kind.WAVE, -1, center, Vec3.ZERO, durationTicks, 0, 0, color, 1.0F, radius, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 1, speed, false, true, false, null, null, null, false);
    }

    /** Divine Sense: a wave that also outlines the given entities as it reaches them and reveals hidden things it passes. */
    public static RenderEffect divineSense(Identifier key, Vec3 center, float radius, float speed, int durationTicks, int color,
                                           int[] entityIds) {
        return new RenderEffect(key, Kind.WAVE, -1, center, Vec3.ZERO, durationTicks, 0, 0, color, 1.0F, radius, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 1, speed, false, true, false, null, null, entityIds, true);
    }

    /** Outlines around blocks, revealed as a wave from the centre reaches them. */
    public static RenderEffect blockOutlines(Identifier key, Vec3 center, float radius, float waveSpeed, int durationTicks, int fadeOut,
                                             long[] blocks, int[] colors) {
        return new RenderEffect(key, Kind.BLOCK_OUTLINES, -1, center, Vec3.ZERO, durationTicks, 0, fadeOut, 0xFFFFFF, 1.0F, radius,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 1, waveSpeed, true, false, false, blocks, colors, null, false);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(key.toString());
        buf.writeVarInt(kind.ordinal());
        buf.writeVarInt(entityId + 1);
        writeVec(buf, position);
        writeVec(buf, offset);
        buf.writeVarInt(durationTicks);
        buf.writeVarInt(fadeIn);
        buf.writeVarInt(fadeOut);
        buf.writeInt(color);
        buf.writeFloat(alpha);
        buf.writeFloat(radius);
        buf.writeFloat(height);
        buf.writeFloat(width);
        buf.writeFloat(pulseSpeed);
        buf.writeFloat(pulseAmplitude);
        buf.writeFloat(flowSpeed);
        buf.writeFloat(flowStrength);
        buf.writeVarInt(bands);
        buf.writeVarInt(streaks);
        buf.writeVarInt(expandPeriod);
        buf.writeVarInt(expandCount);
        buf.writeFloat(waveSpeed);
        buf.writeBoolean(throughWalls);
        buf.writeBoolean(additive);
        buf.writeBoolean(hemisphere);
        buf.writeVarInt(blocks.length);
        for (long b : blocks) buf.writeLong(b);
        for (int c : blockColors) buf.writeInt(c);
        buf.writeVarInt(entityIds.length);
        for (int id : entityIds) buf.writeVarInt(id);
        buf.writeBoolean(reveal);
    }

    public static RenderEffect read(FriendlyByteBuf buf) {
        Identifier key = Identifier.parse(buf.readUtf());
        Kind kind = Kind.values()[buf.readVarInt()];
        int entityId = buf.readVarInt() - 1;
        Vec3 position = readVec(buf), offset = readVec(buf);
        int duration = buf.readVarInt(), fadeIn = buf.readVarInt(), fadeOut = buf.readVarInt();
        int color = buf.readInt();
        float alpha = buf.readFloat(), radius = buf.readFloat(), height = buf.readFloat(), width = buf.readFloat();
        float pulseSpeed = buf.readFloat(), pulseAmplitude = buf.readFloat(), flowSpeed = buf.readFloat(), flowStrength = buf.readFloat();
        int bands = buf.readVarInt(), streaks = buf.readVarInt(), expandPeriod = buf.readVarInt(), expandCount = buf.readVarInt();
        float waveSpeed = buf.readFloat();
        boolean throughWalls = buf.readBoolean(), additive = buf.readBoolean(), hemisphere = buf.readBoolean();
        int n = buf.readVarInt();
        long[] blocks = new long[n];
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) blocks[i] = buf.readLong();
        for (int i = 0; i < n; i++) colors[i] = buf.readInt();
        int[] entityIds = new int[buf.readVarInt()];
        for (int i = 0; i < entityIds.length; i++) entityIds[i] = buf.readVarInt();
        boolean reveal = buf.readBoolean();
        return new RenderEffect(key, kind, entityId, position, offset, duration, fadeIn, fadeOut, color, alpha, radius, height, width,
                pulseSpeed, pulseAmplitude, flowSpeed, flowStrength, bands, streaks, expandPeriod, expandCount, waveSpeed,
                throughWalls, additive, hemisphere, blocks, colors, entityIds, reveal);
    }

    private static void writeVec(FriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x);
        buf.writeDouble(v.y);
        buf.writeDouble(v.z);
    }

    private static Vec3 readVec(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
}
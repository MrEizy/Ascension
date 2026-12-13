package net.zic.ascension.network.render;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * One client-side visual drawn by the UniversalRenderer.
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
        int[] entityIds, boolean reveal,
        Vec3 direction, float roll,
        float vignette, float shake, float fovDelta, String postEffect,
        int outerColor,
        boolean air
) {

    public enum Kind {
        WAVE, BLOCK_OUTLINES, RING, DISC, COLUMN, DOME, SLASH, SCREEN
    }

    public RenderEffect {
        blocks = blocks == null ? new long[0] : blocks;
        blockColors = blockColors == null ? new int[0] : blockColors;
        entityIds = entityIds == null ? new int[0] : entityIds;
        direction = direction == null ? Vec3.ZERO : direction;
        postEffect = postEffect == null ? "" : postEffect;
        offset = offset == null ? Vec3.ZERO : offset;
        position = position == null ? Vec3.ZERO : position;
    }

    public static Identifier unique() {
        return Identifier.fromNamespaceAndPath("ascension", "render/" + UUID.randomUUID());
    }

    public static RenderEffect wave(Identifier key, Vec3 center, float radius, float speed, int durationTicks, int color) {
        return new RenderEffect(key, Kind.WAVE, -1, center, Vec3.ZERO, durationTicks, 0, 0, color, 1.0F, radius, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 1, speed, false, true, false, null, null, null, false, Vec3.ZERO, 0.0F, 0.0F, 0.0F, 0.0F, "", 0, false);
    }

    public static RenderEffect divineSense(Identifier key, Vec3 center, float radius, float speed, int durationTicks, int color,
                                           int[] entityIds) {
        return new RenderEffect(key, Kind.WAVE, -1, center, Vec3.ZERO, durationTicks, 0, 0, color, 1.0F, radius, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 1, speed, false, true, false, null, null, entityIds, true, Vec3.ZERO, 0.0F, 0.0F, 0.0F, 0.0F, "", 0, false);
    }

    public static RenderEffect slash(Identifier key, Vec3 start, Vec3 direction, Vec3 shift, float roll, float blocksPerSecond,
                                     int durationTicks, float length, float bulge, float thickness, int color, int outerColor,
                                     boolean additive, float alpha) {
        return new RenderEffect(key, Kind.SLASH, -1, start, shift, durationTicks, 0, 3, color, alpha, length, bulge, thickness,
                0, 0, 0, 0, 0, 0, 0, 1, blocksPerSecond, true, additive, false, null, null, null, false, direction, roll, 0.0F, 0.0F, 0.0F, "", outerColor, false);
    }

    public static RenderEffect screen(Identifier key, int durationTicks, int fadeIn, int fadeOut, int tint, float vignette, float shake,
                                      float shakeSpeed, float fovDelta, String postEffect, float intensity) {
        return new RenderEffect(key, Kind.SCREEN, -1, Vec3.ZERO, Vec3.ZERO, durationTicks, fadeIn, fadeOut, tint, intensity,
                0, 0, 0, shakeSpeed, 0, 0, 0, 0, 0, 0, 1, 0, false, true, false, null, null, null, false, Vec3.ZERO, 0.0F,
                vignette, shake, fovDelta, postEffect, 0, false);
    }

    public static RenderEffect blockOutlines(Identifier key, Vec3 center, float radius, float waveSpeed, int durationTicks, int fadeOut,
                                             long[] blocks, int[] colors) {
        return new RenderEffect(key, Kind.BLOCK_OUTLINES, -1, center, Vec3.ZERO, durationTicks, 0, fadeOut, 0xFFFFFF, 1.0F, radius,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 1, waveSpeed, true, false, false, blocks, colors, null, false, Vec3.ZERO, 0.0F, 0.0F, 0.0F, 0.0F, "", 0, false);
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
        writeVec(buf, direction);
        buf.writeFloat(roll);
        buf.writeFloat(vignette);
        buf.writeFloat(shake);
        buf.writeFloat(fovDelta);
        buf.writeUtf(postEffect);
        buf.writeInt(outerColor);
        buf.writeBoolean(air);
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
        Vec3 direction = readVec(buf);
        float roll = buf.readFloat();
        float vignette = buf.readFloat(), shake = buf.readFloat(), fovDelta = buf.readFloat();
        String postEffect = buf.readUtf();
        int outerColor = buf.readInt();
        boolean air = buf.readBoolean();
        return new RenderEffect(key, kind, entityId, position, offset, duration, fadeIn, fadeOut, color, alpha, radius, height, width,
                pulseSpeed, pulseAmplitude, flowSpeed, flowStrength, bands, streaks, expandPeriod, expandCount, waveSpeed,
                throughWalls, additive, hemisphere, blocks, colors, entityIds, reveal, direction, roll, vignette, shake, fovDelta, postEffect, outerColor, air);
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
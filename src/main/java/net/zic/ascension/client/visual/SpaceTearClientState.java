package net.zic.ascension.client.visual;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class SpaceTearClientState {
    private static final SpaceTearClientState INSTANCE = new SpaceTearClientState();

    public static final float RIP_SECONDS = 3.6F;

    public static final float CLOSE_SECONDS = 3.6F;
    private static final float FADE_SECONDS = 0.12F;
    private static final int MAX_TRACKED_TEARS = 32;

    private static final float LONG_OPEN_SECONDS = 10.0F;

    private final List<Tear> tears = new ArrayList<>();
    private Identifier currentDimension;

    public record Snapshot(Vec3 center, Vec3 right, Vec3 up, float radius, float time, float seed,
                           float rip, float fade) {
    }

    private SpaceTearClientState() {
    }

    public static SpaceTearClientState get() {
        return INSTANCE;
    }

    public void clear() {
        tears.clear();
        currentDimension = null;
    }

    public void open(UUID id, Identifier dimension, Vec3 center, Vec3 facing, Vec3 upHint,
                     float radius, float durationSeconds) {
        openGate(id, dimension, center, facing, upHint, radius, RIP_SECONDS, 0.0F, durationSeconds, false);
    }

    public void openGate(UUID id, Identifier dimension, Vec3 center, Vec3 facing, Vec3 upHint, float radius,
                         float ripSeconds, float elapsedSeconds, float durationSeconds) {
        openGate(id, dimension, center, facing, upHint, radius, ripSeconds, elapsedSeconds, durationSeconds, true);
    }

    private void openGate(UUID id, Identifier dimension, Vec3 center, Vec3 facing, Vec3 upHint, float radius,
                          float ripSeconds, float elapsedSeconds, float durationSeconds, boolean resync) {
        syncDimension(dimension);
        float rip = Math.max(ripSeconds, 0.5F);
        for (int index = 0; index < tears.size(); index++) {
            Tear tear = tears.get(index);
            if (tear.id.equals(id)) {
                if (resync) {
                    tears.set(index, tear.withTiming(rip, elapsedSeconds - (System.nanoTime() - tear.createdNanos) / 1.0E9F));
                }
                return;
            }
        }
        if (tears.size() >= MAX_TRACKED_TEARS) {
            tears.removeFirst();
        }
        Vec3 normal = facing.lengthSqr() > 1.0E-6D ? facing.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 reference = Math.abs(normal.dot(upHint.normalize())) > 0.95D
                ? (Math.abs(normal.y) > 0.95D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D))
                : upHint;
        Vec3 right = reference.cross(normal).normalize();
        Vec3 up = normal.cross(right).normalize();
        float closeAge = Math.max(durationSeconds, rip);
        float seed = (float) (Math.random() * 97.0D);
        tears.add(new Tear(id, center, right, up, Math.max(radius, 0.25F), closeAge, seed, System.nanoTime(),
                rip, elapsedSeconds, 1.0F));
    }

    public Vec3 close(UUID id) {
        long now = System.nanoTime();
        for (int index = 0; index < tears.size(); index++) {
            Tear tear = tears.get(index);
            if (tear.id.equals(id)) {
                float age = (now - tear.createdNanos) / 1.0E9F;

                float closeAge = tear.ripSeconds <= LONG_OPEN_SECONDS
                        ? Math.max(age, tear.ripSeconds - tear.startOffset) : age;
                if (closeAge < tear.closeAge) {
                    tears.set(index, tear.withClose(closeAge));
                }
                return tear.center;
            }
        }
        return null;
    }

    public List<Snapshot> snapshots(Identifier dimension) {
        syncDimension(dimension);
        long now = System.nanoTime();
        List<Snapshot> snapshots = new ArrayList<>(tears.size());
        for (Iterator<Tear> iterator = tears.iterator(); iterator.hasNext(); ) {
            Tear tear = iterator.next();
            float age = (now - tear.createdNanos) / 1.0E9F;
            if (age >= tear.closeAge + CLOSE_SECONDS) {
                iterator.remove();
                continue;
            }
            snapshots.add(tear.snapshot(age));
        }
        return snapshots;
    }

    private void syncDimension(Identifier dimension) {
        if (currentDimension != null && !currentDimension.equals(dimension)) {
            tears.clear();
        }
        currentDimension = dimension;
    }

    private record Tear(UUID id, Vec3 center, Vec3 right, Vec3 up, float radius, float closeAge, float seed,
                        long createdNanos, float ripSeconds, float startOffset, float closeFromRip) {

        private Tear withClose(float newCloseAge) {
            float from = Mth.clamp((startOffset + newCloseAge) / ripSeconds, 0.0F, 1.0F);
            return new Tear(id, center, right, up, radius, newCloseAge, seed, createdNanos, ripSeconds, startOffset, from);
        }

        private Tear withTiming(float newRipSeconds, float newStartOffset) {
            return new Tear(id, center, right, up, radius, closeAge, seed, createdNanos, newRipSeconds,
                    newStartOffset, closeFromRip);
        }

        private Snapshot snapshot(float age) {
            float rip = age < closeAge
                    ? Mth.clamp((startOffset + age) / ripSeconds, 0.0F, 1.0F)
                    : closeFromRip * (1.0F - Mth.clamp((age - closeAge) / CLOSE_SECONDS, 0.0F, 1.0F));
            float fade = Mth.clamp((closeAge + CLOSE_SECONDS - age) / FADE_SECONDS, 0.0F, 1.0F);
            return new Snapshot(center, right, up, radius, age, seed, rip, fade);
        }
    }
}

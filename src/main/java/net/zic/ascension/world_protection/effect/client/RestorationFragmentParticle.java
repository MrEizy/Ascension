package net.zic.ascension.world_protection.effect.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class RestorationFragmentParticle extends TerrainParticle {
    private final Vec3 origin;
    private final Vec3 target;
    private final float initialSize;
    private final float spin;

    RestorationFragmentParticle(ClientLevel level, BlockPos position, BlockState state, Vec3 origin, Vec3 target,
                                int duration, float size, float spin) {
        super(level, origin.x, origin.y, origin.z, 0, 0, 0, state, position);
        this.origin = origin;
        this.target = target;
        this.initialSize = size;
        this.spin = spin;
        this.quadSize = size * 0.65F;
        this.lifetime = duration;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = this.yd = this.zd = 0.0;
        this.roll = this.oRoll = spin;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (++age >= lifetime) {
            remove();
            return;
        }
        double progress = (double) age / lifetime;
        double eased = progress * progress * (3.0 - 2.0 * progress);
        Vec3 next = origin.lerp(target, eased);
        setPos(next.x, next.y, next.z);
        roll += spin * (float) (1.0 - progress) * 0.12F;
        double growth = Math.min(1.0, progress * 5.0);
        quadSize = initialSize * (float) ((0.65 + 0.35 * growth) * (1.0 - eased * 0.85));
    }
}

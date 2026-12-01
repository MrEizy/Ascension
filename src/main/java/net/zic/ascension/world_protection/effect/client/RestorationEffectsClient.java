package net.zic.ascension.world_protection.effect.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.world_protection.effect.RestorationEffectsPayload;

import java.util.concurrent.ThreadLocalRandom;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class RestorationEffectsClient {
    private static final Direction[] FACES = Direction.values();
    private static ClientLevel currentLevel;
    private static int emitted;
    private static int soundCooldown;

    private RestorationEffectsClient() {
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(RestorationEffectsPayload.TYPE, RestorationEffectsClient::handle);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        syncLevel(Minecraft.getInstance().level);
        emitted = 0;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        syncLevel(null);
    }

    private static void syncLevel(ClientLevel level) {
        if (currentLevel != level) {
            currentLevel = level;
            emitted = 0;
            soundCooldown = 0;
        }
    }

    private static void handle(RestorationEffectsPayload payload, IPayloadContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !level.dimension().identifier().equals(payload.dimension())) {
            return;
        }
        syncLevel(level);
        int fps = minecraft.getFps();
        int budget = fps < 25 ? 4 : fps < 45 ? 12 : 24;
        budget = switch (minecraft.options.particles().get().name()) {
            case "MINIMAL" -> 0;
            case "DECREASED" -> Math.min(budget, 8);
            default -> budget;
        };
        var random = ThreadLocalRandom.current();
        for (var sample : payload.samples()) {
            if ((!payload.visuals() || emitted >= budget) && (!payload.sounds() || soundCooldown > 0)) {
                break;
            }
            BlockPos pos = BlockPos.of(sample.position());
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = Block.stateById(sample.stateId());
            if (state.isAir()) {
                continue;
            }
            Direction face = exposedFace(level, pos, random.nextInt(FACES.length));
            if (face == null) {
                continue;
            }
            Vec3 normal = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
            Vec3 center = Vec3.atCenterOf(pos);
            if (payload.visuals()) {
                int fragments = fps >= 45 ? 3 : 1;
                for (int i = 0; i < fragments && emitted < budget; i++, emitted++) {
                    Vec3 tangent = new Vec3(normal.x == 0 ? random.nextDouble(-0.32, 0.32) : 0,
                            normal.y == 0 ? random.nextDouble(-0.32, 0.32) : 0,
                            normal.z == 0 ? random.nextDouble(-0.32, 0.32) : 0);
                    Vec3 target = center.add(normal.scale(0.53)).add(tangent);
                    Vec3 origin = target.add(normal.scale(random.nextDouble(0.45, 1.2))).add(tangent.scale(1.5));
                    minecraft.particleEngine.add(new RestorationFragmentParticle(level, pos, state, origin, target,
                            random.nextInt(8, 15), (float) random.nextDouble(0.12, 0.24),
                            (float) random.nextDouble(-2.0, 2.0)));
                }
            }
            if (payload.sounds() && soundCooldown == 0) {
                level.playLocalSound(center.x, center.y, center.z, state.getSoundType().getPlaceSound(),
                        SoundSource.BLOCKS, 0.35F, 0.7F + random.nextFloat() * 0.15F, false);
                soundCooldown = 8;
            }
        }
    }

    private static Direction exposedFace(ClientLevel level, BlockPos pos, int offset) {
        for (int i = 0; i < FACES.length; i++) {
            Direction face = FACES[(i + offset) % FACES.length];
            BlockPos neighbour = pos.relative(face);
            if (level.hasChunkAt(neighbour) && !level.getBlockState(neighbour).isSolid()) {
                return face;
            }
        }
        return null;
    }
}

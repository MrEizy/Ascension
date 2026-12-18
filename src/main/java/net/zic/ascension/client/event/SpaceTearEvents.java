package net.zic.ascension.client.event;

import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.client.renderer.SpaceTearRenderer;
import net.zic.ascension.client.visual.SpaceTearClientState;
import net.zic.ascension.common.command.AscensionCommand;
import org.joml.Matrix4f;

import java.util.UUID;

@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class SpaceTearEvents {
    private static final float PREVIEW_RADIUS = 1.7F;
    private static final float PREVIEW_SECONDS = 20.0F;
    private static final double PREVIEW_DISTANCE = 2.0D;
    private SpaceTearEvents() {
    }

    @SubscribeEvent
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
        SpaceTearRenderer.renderTears(
                new Matrix4f(event.getModelViewMatrix()),
                new Matrix4f(event.getLevelRenderState().cameraRenderState.projectionMatrix)
        );
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SpaceTearClientState.get().clear();
    }

    /** Client-only preview, no server involved: /tearpreview [seconds] */
    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tearpreview")
                .requires(AscensionCommand::isAdmin)
                .executes(context -> preview(PREVIEW_SECONDS))
                .then(Commands.argument("seconds", FloatArgumentType.floatArg(3.0F, 300.0F))
                        .executes(context -> preview(FloatArgumentType.getFloat(context, "seconds")))));
    }

    private static int preview(float seconds) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return 0;
        }
        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        forward = forward.lengthSqr() > 1.0E-4D ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 center = player.position().add(forward.scale(PREVIEW_DISTANCE)).add(0.0D, PREVIEW_RADIUS * 0.85D, 0.0D);

        SpaceTearClientState.get().open(UUID.randomUUID(), minecraft.level.dimension().identifier(),
                center, forward.reverse(), new Vec3(0.0D, 1.0D, 0.0D), PREVIEW_RADIUS, seconds);
        playOpenSounds(center);
        return 1;
    }

    /** A cloth-like rip over a low rumble. */
    public static void playOpenSounds(Vec3 center) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        minecraft.level.playLocalSound(center.x, center.y, center.z, SoundEvents.SHEEP_SHEAR,
                SoundSource.AMBIENT, 2.0F, 0.45F, false);
        minecraft.level.playLocalSound(center.x, center.y, center.z, SoundEvents.BEACON_DEACTIVATE,
                SoundSource.AMBIENT, 1.5F, 0.5F, false);
    }

    /** The rip in reverse: a slow, lower pull as the edges draw together. */
    public static void playCloseSound(Vec3 center) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        minecraft.level.playLocalSound(center.x, center.y, center.z, SoundEvents.SHEEP_SHEAR,
                SoundSource.AMBIENT, 1.6F, 0.35F, false);
        minecraft.level.playLocalSound(center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE,
                SoundSource.AMBIENT, 1.2F, 0.5F, false);
    }
}
package net.zic.ascension.client.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreAttachments;
import net.zic.ascension.api.ascension.core.skill.mode.ManualSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ModeEntry;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.client.keybind.ModKeybinds;
import net.zic.ascension.common.gui.data.ClientAscensionData;
import net.zic.ascension.common.gui.elements.skill_casting.SubSkillHotBarContainer;
import net.zic.ascension.impl.core.skill.mode.ManualModeService;
import net.zic.ascension.network.ServerboundCastManualModePacket;
import net.zic.ascension.network.ServerboundSelectManualModePacket;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The mode wheel of a cultivation manual: Shift + the skill wheel key while a manual is the selected hotbar skill. It lists
 * the manual's modes (ManualModeService.modes); the one under the mouse when the wheel closes is picked, and pressing the
 * manual's slot then casts that mode's skill. A mode that needs a full bar is greyed out and can't be picked while the bar
 * isn't full. A mode that is switched on ({@code active_while}, the Dao Foundation mode while Dao Foundation building is
 * on, Tempering while a body manual tempers) is lit up in a lighter colour. Qi Coating skills aren't manuals, so this
 * never opens over them and the coating wheel keeps working. Left-clicking a switchable mode while the wheel is open
 * switches it on or off right there (ServerboundCastManualModePacket) and the light follows; a wheel used that way doesn't
 * change the picked mode when it closes.
 * Ticked and drawn from AscensionCraftClient and AscensionHudOverlay, next to the coating wheel.
 */
@EventBusSubscriber(modid = AscensionCraft.MOD_ID, value = Dist.CLIENT)
public final class ManualModeWheelOverlay {
    private static @Nullable SubSkillHotBarContainer container;
    private static boolean open;
    private static @Nullable Identifier manualId;
    private static List<ModeEntry> modes = List.of();
    //per mode, built when the wheel opens so the render loop doesn't check the bar every frame
    private static boolean[] blocked = new boolean[0];
    private static boolean[] active = new boolean[0];
    private static List<Component> baseNames = List.of();
    //a wheel used to switch a mode on or off leaves the picked mode alone when it closes
    private static boolean switchedThisOpen;
    private static int hovered = -1;

    private ManualModeWheelOverlay() {
    }

    /**
     * Whether the mode wheel should be open right now; the skill wheel stays shut while it is.
     */
    public static boolean wantsOpen() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                && minecraft.level != null
                && minecraft.screen == null
                && !minecraft.player.isSpectator()
                && !minecraft.options.hideGui
                && ModKeybinds.OPEN_SKILL_WHEEL.isDown()
                && minecraft.options.keyShift.isDown()
                && selectedManual() != null;
    }

    public static void onClientTick() {
        boolean shouldOpen = wantsOpen();
        if (shouldOpen && !open) {
            open(selectedManual());
        } else if (!shouldOpen && open) {
            close();
        }

        if (open) {
            updateHover();
            refreshActive(false);
        }
    }

    public static void render(GuiGraphicsExtractor graphics, float partialTick) {
        if (!open || container == null) {
            return;
        }
        RadialWheelLayout.render(graphics, container::render);
    }

    //the selected slot's skill id, if it is acting as a cultivation manual
    private static @Nullable Identifier selectedManual() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        Identifier skill = ClientAscensionData.getSkillCastHandler()
                .map(handler -> handler.getSkill(handler.getSelectedSlot()))
                .orElse(null);
        if (skill == null) {
            return null;
        }
        ManualSkill manual = ManualModeService.manual(skill, minecraft.level.registryAccess());
        return manual != null && manual.isManual() ? skill : null;
    }

    private static void open(@Nullable Identifier openedManual) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (openedManual == null || player == null || minecraft.level == null) {
            return;
        }
        ManualSkill manual = ManualModeService.manual(openedManual, minecraft.level.registryAccess());
        if (manual == null) {
            return;
        }
        if (container == null) {
            container = new SubSkillHotBarContainer();
        }
        open = true;
        manualId = openedManual;
        modes = ManualModeService.modes(manual, minecraft.level.registryAccess());
        blocked = new boolean[modes.size()];
        active = new boolean[modes.size()];
        switchedThisOpen = false;
        boolean barFull = ManualModeService.barFull(player, manual);
        List<Component> names = new ArrayList<>(modes.size());
        for (int i = 0; i < modes.size(); i++) {
            ModeEntry entry = modes.get(i);
            blocked[i] = entry.needsFullBar() && !barFull;
            names.add(ManualModeService.displayName(entry, openedManual, minecraft.level.registryAccess()));
        }
        baseNames = names;
        refreshActive(true);
        ModeEntry picked = ManualModeService.picked(player, openedManual, manual);
        hovered = picked == null ? -1 : modes.indexOf(picked);
        container.setHovered(hovered);
        minecraft.mouseHandler.releaseMouse();
    }

    private static void close() {
        open = false;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null && manualId != null && !switchedThisOpen && hovered >= 0 && hovered < modes.size() && !blocked[hovered]) {
            Identifier picked = modes.get(hovered).id();
            boolean changed = !player.getData(CoreAttachments.MANUAL_MODE_SELECTION).get(manualId).map(picked::equals).orElse(false);
            if (changed) {
                ClientPacketDistributor.sendToServer(new ServerboundSelectManualModePacket(manualId, picked));
                //set it here too, so a press right after closing predicts the same cast the server will run
                player.getData(CoreAttachments.MANUAL_MODE_SELECTION).set(manualId, picked);
            }
        }
        if (minecraft.screen == null) {
            minecraft.mouseHandler.grabMouse();
        }
    }

    /**
     * Re-reads which modes are switched on and relabels the wheel when that changed (or when {@code force}), so a mode
     * switched from the open wheel lights up as soon as the server syncs it.
     */
    private static void refreshActive(boolean force) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (container == null || player == null || manualId == null) {
            return;
        }
        OriginSource source = ClientAscensionData.getSource().orElse(null);
        boolean changed = force;
        for (int i = 0; i < modes.size(); i++) {
            boolean now = ManualModeService.isActive(modes.get(i), player, source, manualId);
            if (now != active[i]) {
                active[i] = now;
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        List<Component> names = new ArrayList<>(modes.size());
        for (int i = 0; i < modes.size(); i++) {
            Component name = baseNames.get(i);
            if (blocked[i]) {
                name = name.copy().withStyle(ChatFormatting.DARK_GRAY);
            } else if (active[i]) {
                name = Component.translatable("gui.ascension.mode_wheel.active", name).withColor(SubSkillHotBarContainer.ACTIVE_TEXT_COLOR);
            }
            names.add(name);
        }
        container.setNames(names);
        container.setActive(active);
    }

    //while the wheel is open the mouse is free: clicks don't reach the game, and a left-click switches a switchable mode
    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (!open || event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        event.setCanceled(true);
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT || manualId == null || hovered < 0 || hovered >= modes.size()
                || blocked[hovered] || modes.get(hovered).activeWhile().isEmpty()) {
            return;
        }
        ClientPacketDistributor.sendToServer(new ServerboundCastManualModePacket(manualId, modes.get(hovered).id()));
        switchedThisOpen = true;
    }

    private static void updateHover() {
        if (modes.isEmpty() || container == null) {
            return;
        }
        int selected = RadialWheelLayout.selectedSlot(Minecraft.getInstance(), modes.size());
        if (selected < 0) {
            return;
        }
        hovered = selected;
        container.setHovered(hovered);
    }
}

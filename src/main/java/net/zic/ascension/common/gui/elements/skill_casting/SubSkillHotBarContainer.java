package net.zic.ascension.common.gui.elements.skill_casting;

import net.lucent.easygui.gui.textures.ITextureData;
import net.lucent.easygui.gui.textures.TextureData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;

import java.util.List;

/**
 * A sub wheel opened over one hotbar skill: the skill wheel's look, with named options to pick around it. Used by the mode
 * wheel (ManualModeWheelOverlay) for a manual's modes and a Qi Coating skill's elements. Options marked active
 * (a mode that is switched on) keep a lighter segment lit behind them.
 */
public class SubSkillHotBarContainer {
    //pale jade: lighter than the hover highlight, so an active option reads as lit without looking picked
    public static final int ACTIVE_TEXT_COLOR = 0xD8FFE8;
    private static final int ACTIVE_SEGMENT_COLOR = 0xB0D8FFE8;
    private static final int WIDTH = 260;
    private static final int WHEEL_LEFT = 34;
    private static final int WHEEL_TOP = 14;
    private static final float WHEEL_SCALE = 3.0F;
    private static final int BACKGROUND_PASSES = 4;
    private static final int WHEEL_SIZE = 192;
    private static final int CENTER = WHEEL_SIZE / 2;
    private static final float SEGMENT_SCALE = 3.0F;
    private static final double LABEL_RADIUS = 60.0D;

    private static final ITextureData WHEEL_BACKGROUND = new TextureData(
            Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "textures/gui/overlay/skill_wheel.png"),
            64,
            64
    );
    private static final Identifier SEGMENT_TEXTURE =
            Identifier.fromNamespaceAndPath(AscensionCraft.MOD_ID, "textures/gui/overlay/skill_wheel_segment_selected.png");
    private static final ITextureData SELECTED_SEGMENT = new TextureData(
            SEGMENT_TEXTURE,
            64,
            32
    );

    private List<Component> names = List.of();
    private int hovered = -1;
    private boolean[] active = new boolean[0];
    //shown in the middle when there is nothing to pick
    private Component emptyText = Component.translatable("gui.ascension.mode_wheel.empty");

    public void setEmptyText(Component emptyText) {
        this.emptyText = emptyText;
    }

    public void setNames(List<Component> names) {
        this.names = List.copyOf(names);
    }

    public void setActive(boolean[] active) {
        this.active = active.clone();
    }

    public void setHovered(int hovered) {
        this.hovered = hovered;
    }

    public double getSegmentDegrees() {
        return 360.0D / Math.max(1, names.size());
    }

    public void render(GuiGraphicsExtractor graphics) {
        renderWheelBackground(graphics);
        if (names.isEmpty()) {
            renderCentered(graphics, emptyText, WHEEL_LEFT + CENTER, WHEEL_TOP + CENTER - 4);
            return;
        }
        renderActiveSegments(graphics);
        renderHoveredSegment(graphics);
        for (int index = 0; index < names.size(); index++) {
            double angle = Math.toRadians(-90.0D + index * getSegmentDegrees());
            int x = (int) Math.round(WHEEL_LEFT + CENTER + Math.cos(angle) * LABEL_RADIUS);
            int y = (int) Math.round(WHEEL_TOP + CENTER + Math.sin(angle) * LABEL_RADIUS) - 4;
            renderCentered(graphics, names.get(index), x, y);
        }
        if (hovered >= 0 && hovered < names.size()) {
            renderCentered(graphics, names.get(hovered), WIDTH / 2, 218);
        }
    }

    private void renderWheelBackground(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(WHEEL_LEFT, WHEEL_TOP);
        graphics.pose().scale(WHEEL_SCALE, WHEEL_SCALE);
        for (int pass = 0; pass < BACKGROUND_PASSES; pass++) {
            WHEEL_BACKGROUND.render(graphics);
        }
        graphics.pose().popMatrix();
    }

    private void renderActiveSegments(GuiGraphicsExtractor graphics) {
        for (int index = 0; index < active.length && index < names.size(); index++) {
            if (!active[index] || index == hovered) {
                continue;
            }
            graphics.pose().pushMatrix();
            graphics.pose().translate(WHEEL_LEFT + CENTER, WHEEL_TOP + CENTER);
            graphics.pose().rotate((float) Math.toRadians(index * getSegmentDegrees()));
            graphics.pose().scale(SEGMENT_SCALE, SEGMENT_SCALE);
            graphics.blit(RenderPipelines.GUI_TEXTURED, SEGMENT_TEXTURE, -32, -32, 0.0F, 0.0F, 64, 32, 64, 32, ACTIVE_SEGMENT_COLOR);
            graphics.pose().popMatrix();
        }
    }

    private void renderHoveredSegment(GuiGraphicsExtractor graphics) {
        if (hovered < 0 || hovered >= names.size()) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(WHEEL_LEFT + CENTER, WHEEL_TOP + CENTER);
        graphics.pose().rotate((float) Math.toRadians(hovered * getSegmentDegrees()));
        graphics.pose().scale(SEGMENT_SCALE, SEGMENT_SCALE);
        SELECTED_SEGMENT.renderAt(graphics, -32, -32);
        graphics.pose().popMatrix();
    }

    private static void renderCentered(GuiGraphicsExtractor graphics, Component text, int centerX, int y) {
        Minecraft minecraft = Minecraft.getInstance();
        graphics.text(minecraft.font, text, centerX - minecraft.font.width(text) / 2, y, 0xFFFFFFFF, true);
    }
}

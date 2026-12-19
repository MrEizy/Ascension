package net.zic.ascension.common.gui.elements.introspection.path_display;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.frame.UIFrame;
import net.lucent.easygui.gui.textures.ITextureData;
import net.lucent.easygui.gui.textures.TextureDataSubsection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.common.gui.data.ClientAscensionData;
import net.zic.ascension.common.gui.elements.general.AscensionTooltip;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PathProgressBar extends RenderableElement {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            AscensionCraft.MOD_ID,
            "textures/gui/main/path_menu/path_menu.png"
    );

    private static final ITextureData PROGRESS_TEXTURE = new TextureDataSubsection(
            TEXTURE, 234, 287, 1, 181, 84, 9
    );

    private Identifier selectedPath;
    private final AscensionTooltip tooltip;

    public PathProgressBar(UIFrame frame) {
        super(frame);
        setWidth(PROGRESS_TEXTURE.getWidth());
        setHeight(PROGRESS_TEXTURE.getHeight());
        tooltip = new AscensionTooltip(frame);
        tooltip.setActive(true);
    }

    public void setPath(Identifier pathId) {
        selectedPath = pathId;
    }

    private double getProgress() {
        if (selectedPath == null) {
            return 0.0D;
        }

        return ClientAscensionData.getPlayer().flatMap(player ->
                ClientAscensionData.getSource().map(source -> {
                    PathInstance<?> pathInstance = AscensionOriginSourceHelper.getPathInstance(source,selectedPath);
                    if (pathInstance == null) {
                        return 0.0D;
                    }
                    double maximum = pathInstance.getMaxProgress( );
                    if (maximum <= 0.0D) {
                        return 0.0D;
                    }
                    return Math.clamp(pathInstance.getProgress() / maximum, 0.0D, 1.0D);
                })
        ).orElse(0.0D);
    }

    private static String formatProgress(double progress) {
        if (!Double.isFinite(progress) || progress <= 0.0D) {
            return "0.00";
        }
        if (progress >= 1.0D) {
            return "100";
        }

        return BigDecimal.valueOf(progress).movePointRight(2)
                .setScale(progress < 0.1D ? 2 : 1, RoundingMode.DOWN)
                .toPlainString();
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        double progress = getProgress();
        int width = (int) Math.round(PROGRESS_TEXTURE.getWidth() * progress);
        if (width > 0) {
            PROGRESS_TEXTURE.render(graphics, width, PROGRESS_TEXTURE.getHeight());
        }

        if (selectedPath != null && isPointBounded(mouseX, mouseY)) {
            tooltip.setText(Component.translatable(
                    "gui.ascension.introspection.path_progress",
                    formatProgress(progress)
            ));
            tooltip.show(mouseX, mouseY);
        }
    }
}

package net.zic.ascension.common.gui.elements.introspection.path_display;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.frame.UIFrame;
import net.lucent.easygui.gui.textures.TextureDataSubsection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.path.PathInstance;
import net.zic.ascension.common.gui.data.ClientAscensionData;
import net.zic.ascension.common.gui.elements.general.AscensionTooltip;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationPath;
import net.zic.ascension.impl.core.path.dao_foundation.DaoFoundationService;
import net.zic.ascension.impl.core.path.realms.MajorRealmDefinition;
import net.zic.ascension.impl.core.path.realms.MinorRealmDefinition;
import net.zic.ascension.impl.core.path.simple.SimplePathData;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * The vertical bar right of the path information on the paths menu: the Dao Foundation of the selected path's current
 * major realm. It fills from the bottom as the tiers climb (Peerless fills it) and takes the colour of the tier held.
 * The Dao Foundation paths themselves are left out of the path list (PathDisplayContainer), so this is where they show.
 */
@NullMarked
public class DaoFoundationBar extends RenderableElement {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            AscensionCraft.MOD_ID,
            "textures/gui/main/path_menu/path_menu.png"
    );

    //one sprite per tier, Weak to Peerless, side by side under the menu
    private static final TextureDataSubsection TIER_SPRITE = new TextureDataSubsection(
            TEXTURE, 234, 287, 175, 184, 9, 84
    );
    private static final int TIER_SPRITE_STRIDE = 11;
    private static final int TIER_SPRITES = 5;

    private final AscensionTooltip tooltip;
    private @Nullable Identifier selectedPath;

    public DaoFoundationBar(UIFrame frame) {
        super(frame);
        setWidth(TIER_SPRITE.width());
        setHeight(TIER_SPRITE.height());
        tooltip = new AscensionTooltip(frame);
        tooltip.setActive(true);
    }

    public void setPath(@Nullable Identifier pathId) {
        selectedPath = pathId;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (selectedPath == null) {
            return;
        }
        Identifier parentId = selectedPath;
        PathInstance<SimplePathData> foundation = ClientAscensionData.getSource()
                .map(source -> DaoFoundationService.daoFoundationOf(source, parentId))
                .orElse(null);
        if (foundation == null || !(foundation.getPath() instanceof DaoFoundationPath path)) {
            return;
        }
        MajorRealmDefinition ladder = path.getRealmDefinition(foundation.getCurrentMajorRealm());
        if (ladder == null || ladder.getMaxRealm() <= 0) {
            return;
        }

        int topTier = ladder.getMaxRealm();
        int tier = Math.clamp(foundation.getCurrentMinorRealm(), 0, topTier);
        double maximum = foundation.getMaxProgress();
        double withinTier = tier >= topTier || maximum <= 0.0D ? 0.0D : Math.clamp(foundation.getProgress() / maximum, 0.0D, 1.0D);
        //the whole bar is the climb from Weak to Peerless
        double fill = tier >= topTier ? 1.0D : (tier + withinTier) / topTier;

        int filled = (int) Math.round(getHeight() * fill);
        if (filled > 0) {
            int sprite = Math.min(tier, TIER_SPRITES - 1);
            int u = TIER_SPRITE.u() + sprite * TIER_SPRITE_STRIDE;
            int v = TIER_SPRITE.v() + getHeight() - filled;
            TIER_SPRITE.renderWithOffestAt(graphics, 0, getHeight() - filled, u, v, getWidth(), filled);
        }

        if (isPointBounded(mouseX, mouseY)) {
            //realmDefinition is null past the last tier
            MinorRealmDefinition current = ladder.realmDefinition(tier);
            if (current == null) {
                return;
            }
            MinorRealmDefinition next = tier >= topTier ? null : ladder.realmDefinition(tier + 1);
            tooltip.setText(next == null
                    ? Component.translatable("gui.ascension.introspection.dao_foundation.complete", current.getName())
                    : Component.translatable("gui.ascension.introspection.dao_foundation", current.getName(),
                            Math.round(withinTier * 100.0D), next.getName()));
            tooltip.show(mouseX, mouseY);
        }
    }
}

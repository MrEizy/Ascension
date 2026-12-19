package net.zic.ascension.common.gui.elements.info;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.frame.UIFrame;
import net.lucent.easygui.gui.layout.PositioningRule;
import net.lucent.easygui.gui.elements.built_in.EasyLabel;
import net.minecraft.network.chat.Component;
import net.zic.ascension.common.gui.elements.general.ScrollBox;

public class DescriptionDisplayContainer extends ScrollBox implements IInformationContainer {
    private static final float DESCRIPTION_SCALE = 1F;

    private final EasyLabel titleLabel;
    private final EasyLabel descriptionLabel;

    private Component currentTitle = Component.empty();
    private Component currentDescription = Component.empty();
    private int observedParentWidth = -1;
    private int observedParentHeight = -1;
    private boolean sizeFromParent;

    public DescriptionDisplayContainer(UIFrame frame, Component title, Component description) {
        this(frame, 0, 0, title, description);
        sizeFromParent = true;
    }

    public DescriptionDisplayContainer(
            UIFrame frame,
            int width,
            int height,
            Component title,
            Component description
    ) {
        super(frame, 9);
        useCustomChildAdditionLogic = false;
        setWidth(Math.max(0, width));
        setHeight(Math.max(0, height));

        titleLabel = new EasyLabel(frame);
        titleLabel.setText(Component.empty());
        titleLabel.setTextPositioningX(PositioningRule.CENTER);
        titleLabel.setTextPositioningY(PositioningRule.CENTER);
        titleLabel.setX(2);
        titleLabel.setY(5);
        titleLabel.setTextColor(0xFFFFFFFF);
        addChild(titleLabel);

        descriptionLabel = new EasyLabel(frame);
        descriptionLabel.setText(Component.empty());
        descriptionLabel.setX(2);
        descriptionLabel.setY(18);
        descriptionLabel.setTextColor(0xFFFFFFFF);
        descriptionLabel.setTextScale(DESCRIPTION_SCALE);
        addChild(descriptionLabel);

        applyDimensions();
        setInformation(title, description);
    }

    public void setInformation(Component title, Component description) {
        Component nextTitle = title == null ? Component.empty() : title;
        Component nextDescription = description == null ? Component.empty() : description;
        if (currentTitle.equals(nextTitle) && currentDescription.equals(nextDescription)) {
            return;
        }
        currentTitle = nextTitle;
        currentDescription = nextDescription;
        resetScroll();

        titleLabel.setText(nextTitle);
        titleLabel.setTextScale(1.0F);

        descriptionLabel.setText(nextDescription);
        descriptionLabel.setTextScale(DESCRIPTION_SCALE);
        applyDimensions();

        setVisible(true);
        setActive(true);
        titleLabel.setVisible(true);
        titleLabel.setActive(true);
        descriptionLabel.setVisible(true);
        descriptionLabel.setActive(true);
        refreshChildVisibility();
    }

    @Override
    public int getMaxYScroll() {
        return Math.max(0, descriptionLabel.getHeight() + 24 - getHeight());
    }

    @Override
    protected void updateVisibility(RenderableElement element) {
        int top = element.getY();
        int bottom = top + element.getHeight();
        boolean visible = bottom > 0 && top < getHeight();
        element.setVisible(visible);
        element.setActive(visible);
    }

    @Override
    public void refresh() {
        if (sizeFromParent && getParent() != null) {
            observedParentWidth = getParent().getWidth();
            observedParentHeight = getParent().getHeight();
            setWidth(observedParentWidth);
            setHeight(observedParentHeight);
        }
        applyDimensions();
    }

    private void applyDimensions() {
        int contentWidth = Math.max(1, getWidth() - 4);
        titleLabel.setWidth(contentWidth);
        titleLabel.setHeight(10);
        titleLabel.setScaleToFit(true);
        descriptionLabel.setWidth(contentWidth);
        descriptionLabel.setAutoHeight();

        setVisible(true);
        setActive(true);
        titleLabel.setVisible(true);
        titleLabel.setActive(true);
        descriptionLabel.setVisible(true);
        descriptionLabel.setActive(true);
        refreshChildVisibility();
    }

    @Override
    public void tick(
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        if (!sizeFromParent || getParent() == null) {
            return;
        }
        if (getParent().getWidth() != observedParentWidth
                || getParent().getHeight() != observedParentHeight) {
            refresh();
        }
    }
}

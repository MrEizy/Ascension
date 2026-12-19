package net.zic.ascension.common.gui.elements.general;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.frame.UIFrame;
import net.lucent.easygui.gui.events.EasyEvents;
import net.lucent.easygui.gui.events.type.EasyEvent;
import net.lucent.easygui.gui.events.type.EasyMouseEvent;

public class ScrollBox extends RenderableElement {
    public boolean useCustomChildAdditionLogic = true;

    private int yOffset;
    private final int scrollRate;

    public ScrollBox(UIFrame frame, int scrollRate) {
        super(frame);
        this.scrollRate = Math.max(1, scrollRate);
        setCullable(true);
        addEventListener(EasyEvents.MOUSE_SCROLL_EVENT, this::onMouseScroll);
    }

    private void onMouseScroll(EasyEvent event) {
        if (event.isCanceled() || !(event instanceof EasyMouseEvent mouseEvent)) {
            return;
        }
        if (mouseEvent.getScrollY() == 0.0D
                || !isPointBounded((int) mouseEvent.getMouseX(), (int) mouseEvent.getMouseY())) {
            return;
        }

        int previousOffset = yOffset;
        scroll(mouseEvent.getScrollY() < 0.0D ? -1 : 1);
        if (previousOffset != yOffset) {
            event.setCanceled(true);
        }
    }

    public int getMaxYScroll() {
        int bottom = 0;
        for (RenderableElement child : getChildren()) {
            bottom = Math.max(
                    bottom,
                    child.getTransform().getRawY() + child.getHeight() + yOffset
            );
        }
        return Math.max(0, bottom - getHeight());
    }

    protected void updatePos(RenderableElement element) {
        if (getChildren().isEmpty()) {
            return;
        }

        RenderableElement lastChild = getChildren().getLast();
        int nextX = lastChild.getTransform().getRawX() + lastChild.getWidth();
        if (nextX + element.getWidth() <= getWidth()) {
            element.setX(nextX);
            element.setY(lastChild.getTransform().getRawY());
            return;
        }

        element.setX(0);
        element.setY(
                lastChild.getTransform().getRawY() + lastChild.getHeight()
        );
    }

    @Override
    public void addChild(RenderableElement element) {
        if (useCustomChildAdditionLogic) {
            updatePos(element);
        }
        super.addChild(element);
        updateVisibility(element);
    }

    protected void updateVisibility(RenderableElement element) {
        int top = element.getY();
        int bottom = top + element.getHeight();
        boolean visible = bottom > 0 && top < getHeight();
        element.setVisible(visible);
        element.setActive(visible);
    }

    protected final int getYOffset() {
        return yOffset;
    }

    protected final void refreshChildVisibility() {
        for (RenderableElement child : getChildren()) {
            updateVisibility(child);
        }
    }

    private void updateChildrenY(int change) {
        for (RenderableElement child : getChildren()) {
            child.setY(child.getY() + change);
            updateVisibility(child);
        }
    }

    public void resetScroll() {
        if (yOffset == 0) {
            refreshChildVisibility();
            return;
        }

        int oldYOffset = yOffset;
        yOffset = 0;
        updateChildrenY(oldYOffset);
    }

    public void scroll(int amount) {
        int maximum = getMaxYScroll();
        if (maximum <= 0) {
            if (yOffset != 0) {
                int oldYOffset = yOffset;
                yOffset = 0;
                updateChildrenY(oldYOffset);
            }
            return;
        }

        int change = Math.abs(amount) * scrollRate;
        int oldYOffset = yOffset;
        if (amount < 0) {
            yOffset = Math.min(yOffset + change, maximum);
        } else {
            yOffset = Math.max(0, yOffset - change);
        }
        updateChildrenY(oldYOffset - yOffset);
    }

    public void setScrollOffset(int offset) {
        int clamped = Math.max(0, Math.min(offset, getMaxYScroll()));
        if (clamped == yOffset) {
            return;
        }

        int oldYOffset = yOffset;
        yOffset = clamped;
        updateChildrenY(oldYOffset - yOffset);
    }
}

package com.animegacha.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Minimal framed button with violet glow on hover. */
public class AGButton extends AbstractButton {
    private final Runnable action;
    public int accent = Theme.ACCENT;
    public boolean selected;

    public AGButton(int x, int y, int w, int h, Component msg, Runnable action) {
        super(x, y, w, h, msg);
        this.action = action;
    }

    public AGButton accent(int color) {
        this.accent = color;
        return this;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        boolean hover = isHoveredOrFocused() && active;
        int bg = !active ? 0xC0201D27 : selected ? Theme.withAlpha(accent, 0x55) : hover ? 0xE0302A40 : 0xE0231F2D;
        g.fill(getX(), getY(), getX() + width, getY() + height, bg);
        int border = !active ? Theme.DIM : (hover || selected) ? accent : Theme.BORDER;
        g.renderOutline(getX(), getY(), width, height, border);
        if (hover) g.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height - 1, accent);
        var font = Minecraft.getInstance().font;
        int color = active ? Theme.TEXT : Theme.DIM;
        Component msg = getMessage();
        int tw = font.width(msg);
        if (tw > width - 4) {
            g.pose().pushPose();
            float s = (width - 4) / (float) tw;
            g.pose().translate(getX() + 2, getY() + (height - 8 * s) / 2F, 0);
            g.pose().scale(s, s, 1);
            g.drawString(font, msg, 0, 0, color, false);
            g.pose().popPose();
        } else {
            g.drawString(font, msg, getX() + (width - tw) / 2, getY() + (height - 8) / 2, color, false);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}

package com.animegacha.client.gui;

import com.animegacha.client.ClientData;
import com.animegacha.network.AGNetwork;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base for all Anime Gacha screens: dark backdrop, tab bar, responsive content box, crystal counter.
 * Screens only display data and send {@link ActionPacket} requests.
 */
public abstract class AGScreen extends Screen {
    public static final String[] TABS = {"summon", "collection", "status", "skills", "quests"};
    protected final int tab;
    protected int left, top, boxW, boxH;
    protected int seenVersion = -1;
    protected int ticks;

    protected AGScreen(int tab) {
        super(Lang.tr("gui.title"));
        this.tab = tab;
    }

    public static Screen create(int tab) {
        return switch (tab) {
            case 1 -> new CollectionScreen();
            case 2 -> new StatusScreen();
            case 3 -> new SkillTreeScreen();
            case 4 -> new QuestScreen();
            default -> new GachaScreen();
        };
    }

    @Override
    protected void init() {
        boxW = Math.min(width - 12, 520);
        boxH = Math.min(height - 34, 330);
        left = (width - boxW) / 2;
        top = Math.max(26, (height - boxH) / 2 + 8);
        int tw = Math.min(90, (boxW - 8) / TABS.length);
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            AGButton b = new AGButton(left + i * (tw + 2), top - 20, tw, 16, Lang.tr("gui.tab." + TABS[i]), () -> {
                if (idx != tab) minecraft.setScreen(create(idx));
            });
            b.selected = i == tab;
            addRenderableWidget(b);
        }
        seenVersion = ClientData.version;
        build();
        if (!ClientData.received) send(ActionPacket.of(ActionPacket.Action.REQUEST_SYNC));
    }

    /** Add widgets for the current data. Called again whenever new server data arrives. */
    protected abstract void build();

    protected abstract void renderContent(GuiGraphics g, int mx, int my, float pt);

    protected void send(ActionPacket p) {
        AGNetwork.sendToServer(p);
    }

    @Override
    public void tick() {
        ticks++;
        GuiUtil.tickDisplays();
        if (seenVersion != ClientData.version) {
            seenVersion = ClientData.version;
            rebuildWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g) {
        g.fillGradient(0, 0, width, height, 0xE00B0A0E, 0xF0141020);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(left - 4, top - 4, left + boxW + 4, top + boxH + 4, Theme.BG);
        g.renderOutline(left - 4, top - 4, boxW + 8, boxH + 8, Theme.BORDER);
        g.fill(left - 4, top - 4, left + boxW + 4, top - 3, Theme.ACCENT_SOFT);
        Component crystals = Lang.tr("gui.crystals", ClientData.DATA.crystals);
        int cw = font.width(crystals);
        int tw = Math.min(90, (boxW - 8) / TABS.length);
        if (left + TABS.length * (tw + 2) + cw + 4 < left + boxW) g.drawString(font, crystals, left + boxW - cw, top - 16, Theme.ACCENT, true);
        renderContent(g, mx, my, pt);
        super.render(g, mx, my, pt);
        renderOverlay(g, mx, my, pt);
    }

    /** Tooltips etc. drawn above widgets. */
    protected void renderOverlay(GuiGraphics g, int mx, int my, float pt) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

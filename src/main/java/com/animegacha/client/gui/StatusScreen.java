package com.animegacha.client.gui;

import com.animegacha.capability.PlayerData;
import com.animegacha.client.ClientData;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.classes.ClassDefinition;
import com.animegacha.player.classes.ClassManager;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Player status: model, level, rank, class, stats with allocation, derived values, class choice. */
public class StatusScreen extends AGScreen {
    private Component tooltip;

    public StatusScreen() {
        super(2);
    }

    private int modelW() {
        return Math.max(100, boxW / 4);
    }

    @Override
    protected void build() {
        PlayerData d = ClientData.DATA;
        int sx = left + modelW() + 4;
        int y = top + 62;
        for (Stat s : Stat.values()) {
            AGButton plus = new AGButton(sx + 120, y - 2, 14, 12, Component.literal("+"),
                    () -> send(ActionPacket.of(ActionPacket.Action.ALLOCATE_STAT, s.name(), "", Screen.hasShiftDown() ? Math.min(5, d.statPoints) : 1)));
            plus.active = d.statPoints > 0;
            addRenderableWidget(plus.accent(0xFF000000 | s.color));
            y += 14;
        }
        // class selection
        if (choosingClass(d)) {
            List<ClassDefinition> classes = new ArrayList<>();
            for (ClassDefinition c : AGData.CLASSES.values()) if (c.available && !c.id.equals(d.primaryClass)) classes.add(c);
            classes.sort(Comparator.comparing(c -> c.id.toString()));
            int sx2 = left + modelW() + 4, sw = boxW - modelW() - 4;
            if (columnFits(sx2, sw)) {
                // vertical list in the right column (replaces the combat values while the choice is pending)
                int cx = sx2 + 150, bw = Math.min(140, sw - 156), rowH = Math.max(14, Math.min(18, (boxH - 62 - 30) / Math.max(1, classes.size())));
                for (int i = 0; i < classes.size(); i++) {
                    ClassDefinition c = classes.get(i);
                    addRenderableWidget(new AGButton(cx, top + 60 + i * rowH, bw, rowH - 2, c.name(),
                            () -> send(ActionPacket.of(ActionPacket.Action.CHOOSE_CLASS, c.id.toString()))).accent(0xFF000000 | c.color));
                }
            } else {
                int cx = sx2, cy = top + boxH - 44, bw = Math.max(50, (sw - 4) / Math.max(1, classes.size()) - 2);
                for (int i = 0; i < classes.size(); i++) {
                    ClassDefinition c = classes.get(i);
                    addRenderableWidget(new AGButton(cx + i * (bw + 2), cy, bw, 18, c.name(),
                            () -> send(ActionPacket.of(ActionPacket.Action.CHOOSE_CLASS, c.id.toString()))).accent(0xFF000000 | c.color));
                }
            }
        }
    }

    private static boolean choosingClass(PlayerData d) {
        return d.level >= AGConfig.CLASS_UNLOCK_LEVEL.get() && (d.primaryClass == null || (d.secondaryClass == null && d.rank.atLeast(ClassManager.SECOND_CLASS_RANK)));
    }

    private static boolean columnFits(int sx, int sw) {
        return sx + 150 + 110 <= sx + sw;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        tooltip = null;
        PlayerData d = ClientData.DATA;
        CompoundTag dv = d.derived;
        int mw = modelW();
        GuiUtil.glowPanel(g, left, top, mw, boxH, 0xFF000000 | d.rank.color);
        if (minecraft.player != null) {
            float yaw = (float) Math.toDegrees(Math.atan2(left + mw / 2.0 - mx, 120)) * 0.6F;
            GuiUtil.renderEntity(g, left + mw / 2, top + boxH - 30, Math.max(30, Math.min(70, (boxH - 80) / 2)), -yaw, minecraft.player);
            GuiUtil.centered(g, font, minecraft.player.getName(), left + mw / 2, top + 6, Theme.TEXT);
        }
        GuiUtil.centered(g, font, d.rank.title(), left + mw / 2, top + 18, 0xFF000000 | d.rank.color);

        int sx = left + mw + 4, sw = boxW - mw - 4;
        GuiUtil.panel(g, sx - 2, top, sw + 2, boxH);
        GuiUtil.scaled(g, font, Lang.tr("gui.level", d.level), sx + 2, top + 6, Theme.TEXT, 1.3F);
        long need = dv.contains("expNeeded") ? dv.getLong("expNeeded") : 1;
        GuiUtil.bar(g, sx + 2, top + 22, sw - 10, 5, d.exp / (double) Math.max(1, need), Theme.ACCENT);
        g.drawString(font, d.exp + " / " + need, sx + 2, top + 30, Theme.MUTED, false);
        ClassDefinition c1 = d.primaryClass == null ? null : AGData.CLASSES.get(d.primaryClass);
        ClassDefinition c2 = d.secondaryClass == null ? null : AGData.CLASSES.get(d.secondaryClass);
        Component cls = c1 == null ? Lang.tr("gui.no_class") : c2 == null ? c1.name() : c1.name().copy().append(" / ").append(c2.name());
        GuiUtil.text(g, font, Lang.tr("gui.class", cls), sx + sw / 2, top + 6, Theme.TEXT);
        GuiUtil.text(g, font, Lang.tr("gui.stat_points", d.statPoints), sx + 2, top + 46, d.statPoints > 0 ? Theme.GOLD : Theme.MUTED);
        GuiUtil.text(g, font, Lang.tr("gui.skill_points", d.skillPoints), sx + 14 + font.width(Lang.tr("gui.stat_points", d.statPoints)), top + 46, d.skillPoints > 0 ? Theme.GOLD : Theme.MUTED);

        int y = top + 62;
        for (Stat s : Stat.values()) {
            g.fill(sx + 2, y, sx + 6, y + 8, 0xFF000000 | s.color);
            GuiUtil.text(g, font, s.title(), sx + 10, y, Theme.TEXT);
            g.drawString(font, String.valueOf(d.stat(s)), sx + 90, y, Theme.TEXT, false);
            if (GuiUtil.inside(mx, my, sx + 2, y, 116, 10)) tooltip = Lang.tr("stat.desc." + s.name().toLowerCase());
            y += 14;
        }
        GuiUtil.text(g, font, Lang.tr("gui.shift_hint"), sx + 2, y + 2, Theme.DIM);

        // derived
        int dx = sx + 150, dy = top + 62;
        boolean picking = choosingClass(d) && columnFits(sx, sw);
        if (picking) {
            GuiUtil.text(g, font, Lang.tr(d.primaryClass == null ? "gui.choose_class" : "gui.choose_second_class"), dx, dy - 12, Theme.GOLD);
            dy = top + boxH;
        } else {
        if (dx + 120 > sx + sw) {
            dx = sx + 2;
            dy = y + 14;
        }
        GuiUtil.text(g, font, Lang.tr("gui.derived"), dx, dy - 12, Theme.ACCENT);
        dy = line(g, dx, dy, "stat.max_health", String.format("%.1f", dv.getDouble("maxHealth")));
        dy = line(g, dx, dy, "stat.attack", String.format("%.1f", dv.getDouble("attack")));
        dy = line(g, dx, dy, "stat.armor", String.format("%.1f", dv.getDouble("armor")));
        dy = line(g, dx, dy, "stat.crit", pct(dv.getDouble("crit")));
        dy = line(g, dx, dy, "stat.crit_damage", "x" + String.format("%.2f", dv.getDouble("critDamage")));
        dy = line(g, dx, dy, "stat.dodge", pct(dv.getDouble("dodge")));
        dy = line(g, dx, dy, "stat.magic", "+" + pct(dv.getDouble("magic")));
        dy = line(g, dx, dy, "stat.ranged", "+" + pct(dv.getDouble("ranged")));
        dy = line(g, dx, dy, "stat.mana", String.format("%.0f / %.0f", ClientData.mana, ClientData.maxMana));
        dy = line(g, dx, dy, "stat.stamina", String.format("%.0f / %.0f", ClientData.stamina, ClientData.maxStamina));
        dy = line(g, dx, dy, "stat.luck", "+" + pct(dv.getDouble("luck")));
        if (dv.contains("statsEnabled") && !dv.getBoolean("statsEnabled")) {
            GuiUtil.text(g, font, Lang.tr("gui.stats_disabled"), dx, dy + 2, Theme.BAD);
            dy += 12;
        }
        }
        // achievements / counters
        int ay = Math.max(y + 20, dy + 8);
        if (ay + 30 < top + boxH - 46) {
            GuiUtil.text(g, font, Lang.tr("gui.achievements"), sx + 2, ay, Theme.ACCENT);
            ay += 12;
            GuiUtil.text(g, font, Lang.tr("gui.counter.kills", d.counter("kills"), d.counter("boss_kills")), sx + 2, ay, Theme.MUTED);
            ay += 10;
            GuiUtil.text(g, font, Lang.tr("gui.counter.world", d.visitedDimensions.size(), d.discoveredStructures.size(), d.totalPulls), sx + 2, ay, Theme.MUTED);
        }
        if (picking) {
            // header already drawn in the right column
        } else if (d.level >= AGConfig.CLASS_UNLOCK_LEVEL.get() && d.primaryClass == null)
            GuiUtil.text(g, font, Lang.tr("gui.choose_class"), sx + 2, top + boxH - 56, Theme.GOLD);
        else if (d.primaryClass == null)
            GuiUtil.text(g, font, Lang.tr("gui.class_at", AGConfig.CLASS_UNLOCK_LEVEL.get()), sx + 2, top + boxH - 14, Theme.DIM);
        else if (d.secondaryClass == null && d.rank.atLeast(ClassManager.SECOND_CLASS_RANK))
            GuiUtil.text(g, font, Lang.tr("gui.choose_second_class"), sx + 2, top + boxH - 56, Theme.GOLD);
        if (d.rank.next() != d.rank)
            GuiUtil.text(g, font, Lang.tr("gui.next_rank", d.rank.next().title(), d.rank.next().minLevel), sx + 2, top + boxH - 24 + (d.primaryClass == null ? -0 : 10), Theme.DIM);
    }

    private static String pct(double v) {
        return String.format("%.1f%%", v * 100);
    }

    private int line(GuiGraphics g, int x, int y, String key, String value) {
        GuiUtil.text(g, font, Lang.tr(key), x, y, Theme.MUTED);
        g.drawString(font, value, x + 118 - font.width(value), y, Theme.TEXT, false);
        return y + 10;
    }

    @Override
    protected void renderOverlay(GuiGraphics g, int mx, int my, float pt) {
        if (tooltip != null) g.renderTooltip(font, font.split(tooltip, 200), mx, my);
    }
}

package com.animegacha.client.gui;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.PlayerData;
import com.animegacha.client.ClientData;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.player.classes.ClassDefinition;
import com.animegacha.player.classes.ClassManager;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.player.skills.SkillNode;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Class skill trees (nodes with connectors, unlock on click), ability slot assignment and reset. */
public class SkillTreeScreen extends AGScreen {
    private static final int NODE = 20, GAP_X = 34, GAP_Y = 30;
    private static ResourceLocation viewing;
    private static ResourceLocation selectedAbility;
    private final List<Component> tooltip = new ArrayList<>();
    private int treeX, treeY, treeW, treeH;
    private double panX, panY;

    public SkillTreeScreen() {
        super(3);
    }

    private List<ClassDefinition> viewable() {
        PlayerData d = ClientData.DATA;
        List<ClassDefinition> l = new ArrayList<>(PlayerAbilities.classes(d));
        if (l.isEmpty()) {
            for (ClassDefinition c : AGData.CLASSES.values()) if (c.available) l.add(c);
            l.sort(Comparator.comparing(c -> c.id.toString()));
        }
        return l;
    }

    private ClassDefinition current() {
        List<ClassDefinition> l = viewable();
        for (ClassDefinition c : l) if (c.id.equals(viewing)) return c;
        if (l.isEmpty()) return null;
        viewing = l.get(0).id;
        return l.get(0);
    }

    private int sideW() {
        return Math.max(120, boxW / 4);
    }

    @Override
    protected void build() {
        PlayerData d = ClientData.DATA;
        List<ClassDefinition> l = viewable();
        current();
        int bw = Math.min(80, (boxW - sideW() - 8) / Math.max(1, l.size()) - 2);
        for (int i = 0; i < l.size(); i++) {
            ClassDefinition c = l.get(i);
            AGButton b = new AGButton(left + 4 + i * (bw + 2), top + 4, bw, 16, c.name(), () -> {
                viewing = c.id;
                panX = panY = 0;
                rebuildWidgets();
            }).accent(0xFF000000 | c.color);
            b.selected = c.id.equals(viewing);
            addRenderableWidget(b);
        }
        treeX = left + 4;
        treeY = top + 24;
        treeW = boxW - sideW() - 12;
        treeH = boxH - 28;

        int sx = left + boxW - sideW();
        int slots = d.unlockedSlots(AGConfig.BASE_ABILITY_SLOTS.get(), AGConfig.MAX_ABILITY_SLOTS.get());
        for (int i = 0; i < PlayerData.MAX_SLOTS; i++) {
            final int slot = i;
            AbilityDefinition a = d.abilitySlots[i] == null ? null : AGData.ABILITIES.get(d.abilitySlots[i]);
            Component label = Component.literal((i + 1) + ": ").append(i >= slots ? Lang.tr("gui.slot_locked") : a == null ? Lang.tr("gui.slot_empty") : a.name());
            AGButton b = new AGButton(sx, top + 18 + i * 18, sideW() - 4, 16, label, () -> {
                send(ActionPacket.of(ActionPacket.Action.SET_SLOT, selectedAbility == null ? "" : selectedAbility.toString(), "", slot));
                selectedAbility = null;
            });
            b.active = i < slots;
            addRenderableWidget(b);
        }
        int ay = top + 18 + PlayerData.MAX_SLOTS * 18 + 16;
        List<ResourceLocation> avail = new ArrayList<>(PlayerAbilities.available(d));
        int max = Math.max(0, (top + boxH - 28 - ay) / 16);
        for (int i = 0; i < Math.min(max, avail.size()); i++) {
            ResourceLocation id = avail.get(i);
            AbilityDefinition a = AGData.ABILITIES.get(id);
            if (a == null) continue;
            AGButton b = new AGButton(sx, ay + i * 16, sideW() - 4, 14, a.name(), () -> {
                selectedAbility = id.equals(selectedAbility) ? null : id;
                rebuildWidgets();
            }).accent(0xFF000000 | a.iconColor);
            b.selected = id.equals(selectedAbility);
            addRenderableWidget(b);
        }
        AGButton reset = new AGButton(sx, top + boxH - 24, sideW() - 4, 20, Lang.tr("gui.reset_skills", AGConfig.SKILL_RESET_CRYSTAL_COST.get()),
                () -> send(ActionPacket.of(ActionPacket.Action.RESET_SKILLS)));
        reset.active = !d.unlockedNodes.isEmpty();
        addRenderableWidget(reset.accent(Theme.BAD));
    }

    private int nodeX(SkillNode n) {
        return treeX + 12 + (int) panX + n.x() * GAP_X;
    }

    private int nodeY(SkillNode n) {
        return treeY + 18 + (int) panY + n.y() * GAP_Y;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (GuiUtil.inside(mx, my, treeX, treeY, treeW, treeH)) {
            panX += dx;
            panY += dy;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        ClassDefinition c = current();
        if (c == null) return false;
        for (SkillNode n : c.nodes) {
            if (GuiUtil.inside(mx, my, nodeX(n), nodeY(n), NODE, NODE) && GuiUtil.inside(mx, my, treeX, treeY, treeW, treeH)) {
                if (ClassManager.checkNode(ClientData.DATA, c, n) == null) send(ActionPacket.of(ActionPacket.Action.UNLOCK_NODE, c.id.toString(), n.id(), 0));
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        tooltip.clear();
        PlayerData d = ClientData.DATA;
        GuiUtil.panel(g, treeX - 4, treeY - 2, treeW + 8, treeH + 4);
        int sx = left + boxW - sideW();
        GuiUtil.panel(g, sx - 4, top, sideW() + 4, boxH);
        GuiUtil.text(g, font, Lang.tr("gui.ability_slots"), sx, top + 6, Theme.ACCENT);
        GuiUtil.clipped(g, font, Lang.tr(selectedAbility == null ? "gui.learned_abilities" : "gui.pick_slot"), sx, top + 18 + PlayerData.MAX_SLOTS * 18 + 4, sideW() - 6, selectedAbility == null ? Theme.ACCENT : Theme.GOLD);
        ClassDefinition c = current();
        if (c == null) {
            GuiUtil.centered(g, font, Lang.tr("gui.no_classes"), treeX + treeW / 2, treeY + treeH / 2, Theme.MUTED);
            return;
        }
        boolean mine = c.id.equals(d.primaryClass) || c.id.equals(d.secondaryClass);
        Component sp = Lang.tr("gui.skill_points", d.skillPoints);
        int spX = treeX + treeW - font.width(sp) - 4;
        GuiUtil.text(g, font, sp, spX, treeY + treeH - 12, Theme.GOLD);
        if (!mine) GuiUtil.clipped(g, font, Lang.tr("gui.preview_class", AGConfig.CLASS_UNLOCK_LEVEL.get()), treeX + 4, treeY + treeH - 12, spX - treeX - 12, Theme.MUTED);
        g.enableScissor(treeX, treeY, treeX + treeW, treeY + treeH);
        int col = 0xFF000000 | c.color;
        // connectors (L-shaped)
        for (SkillNode n : c.nodes) {
            for (String req : n.requires()) {
                SkillNode r = c.node(req);
                if (r == null) continue;
                boolean on = d.unlockedNodes.contains(PlayerAbilities.nodeKey(c.id, r.id()));
                int lc = on ? col : Theme.BORDER;
                int x1 = nodeX(r) + NODE / 2, y1 = nodeY(r) + NODE / 2, x2 = nodeX(n) + NODE / 2, y2 = nodeY(n) + NODE / 2;
                int midY = (y1 + y2) / 2;
                g.fill(x1 - 1, Math.min(y1, midY), x1 + 1, Math.max(y1, midY) + 1, lc);
                g.fill(Math.min(x1, x2) - 1, midY - 1, Math.max(x1, x2) + 1, midY + 1, lc);
                g.fill(x2 - 1, Math.min(midY, y2), x2 + 1, Math.max(midY, y2) + 1, lc);
            }
        }
        for (SkillNode n : c.nodes) {
            int x = nodeX(n), y = nodeY(n);
            boolean unlocked = d.unlockedNodes.contains(PlayerAbilities.nodeKey(c.id, n.id()));
            Component reason = ClassManager.checkNode(d, c, n);
            boolean can = reason == null;
            int fill = unlocked ? Theme.withAlpha(col, 0xD0) : can ? Theme.PANEL_HI : 0xE0141218;
            boolean ultimate = "ultimate".equals(n.type());
            g.fill(x, y, x + NODE, y + NODE, fill);
            g.renderOutline(x, y, NODE, NODE, unlocked ? Theme.TEXT : can ? (ticks / 10 % 2 == 0 ? Theme.GOLD : col) : Theme.BORDER);
            if (ultimate) g.renderOutline(x - 2, y - 2, NODE + 4, NODE + 4, Theme.withAlpha(Theme.GOLD, 0xA0));
            String glyph = glyph(n);
            g.drawString(font, glyph, x + NODE / 2 - font.width(glyph) / 2, y + 6, unlocked ? 0xFF101010 : Theme.TEXT, false);
            if (GuiUtil.inside(mx, my, x, y, NODE, NODE) && GuiUtil.inside(mx, my, treeX, treeY, treeW, treeH)) {
                tooltip.add(Component.translatable(c.nodeKey(n)).withStyle(s -> s.withColor(col)));
                tooltip.add(Lang.tr("skill.type." + n.type()).withStyle(s -> s.withColor(Theme.MUTED)));
                if (n.ability() != null) {
                    AbilityDefinition a = AGData.ABILITIES.get(n.ability());
                    if (a != null) {
                        tooltip.add(a.description());
                        tooltip.add(Lang.tr("gui.ability_costs", (int) a.manaCost, (int) a.staminaCost, a.cooldown / 20.0));
                    }
                }
                for (Map.Entry<String, Double> e : n.bonuses().entrySet())
                    tooltip.add(Lang.tr("bonus." + e.getKey(), fmt(e.getValue())).withStyle(s -> s.withColor(Theme.GOOD)));
                for (Map.Entry<String, Double> e : n.upgrade().entrySet())
                    tooltip.add(Lang.tr("upgrade." + e.getKey(), String.format("x%.2f", e.getValue())).withStyle(s -> s.withColor(Theme.GOOD)));
                tooltip.add(Lang.tr("gui.node_cost", n.cost(), n.level(), n.rank()).withStyle(s -> s.withColor(Theme.MUTED)));
                tooltip.add(unlocked ? Lang.tr("gui.unlocked").withStyle(s -> s.withColor(Theme.GOOD))
                        : can ? Lang.tr("gui.click_unlock").withStyle(s -> s.withColor(Theme.GOLD)) : reason.copy().withStyle(s -> s.withColor(Theme.BAD)));
            }
        }
        g.disableScissor();
    }

    private static String fmt(double v) {
        return Math.abs(v) < 1 ? String.format("%.0f%%", v * 100) : String.format("%.1f", v);
    }

    private static String glyph(SkillNode n) {
        if (!n.icon().isEmpty()) return n.icon().substring(0, Math.min(2, n.icon().length()));
        return switch (n.type()) {
            case "active" -> "A";
            case "passive" -> "P";
            case "upgrade" -> "U";
            case "specialization" -> "S";
            case "ultimate" -> "★";
            default -> "+";
        };
    }

    @Override
    protected void renderOverlay(GuiGraphics g, int mx, int my, float pt) {
        if (!tooltip.isEmpty()) g.renderComponentTooltip(font, tooltip, mx, my);
    }
}

package com.animegacha.client.gui;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.CharacterStats;
import com.animegacha.character.data.CostumeDefinition;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.character.data.InheritanceDefinition;
import com.animegacha.character.progression.CharacterLeveling;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.progression.InheritanceManager;
import com.animegacha.character.progression.Progression;
import com.animegacha.player.rank.Rank;
import com.animegacha.character.relationship.BondManager;
import com.animegacha.client.ClientData;
import com.animegacha.data.AGData;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.registry.ModItems;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Character detail page: rotatable 3D model, info, abilities and inheritance, gear, costumes, bond and stories. */
public class CharacterScreen extends AGScreen {
    private static final String[] SECTIONS = {"info", "abilities", "gear", "costumes", "bond"};
    private static int section;
    private final Screen parent;
    private final ResourceLocation id;
    private float yaw = 20F;
    private boolean dragging;
    private String previewForm = "base";
    private final List<Runnable> overlays = new ArrayList<>();
    private Component tooltip;

    public CharacterScreen(Screen parent, ResourceLocation id) {
        super(1);
        this.parent = parent;
        this.id = id;
    }

    private CharacterDefinition def() {
        return AGData.CHARACTERS.get(id);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent instanceof AGScreen ? AGScreen.create(1) : parent);
    }

    private int modelW() {
        return Math.max(110, boxW / 3);
    }

    @Override
    protected void build() {
        CharacterDefinition c = def();
        if (c == null) return;
        PlayerData d = ClientData.DATA;
        CharacterProgress p = d.character(id);
        int mw = modelW();
        addRenderableWidget(new AGButton(left + 4, top + 4, 40, 16, Lang.tr("gui.back"), this::onClose));
        int sx = left + mw + 4, sw = (boxW - mw - 8) / SECTIONS.length - 2;
        for (int i = 0; i < SECTIONS.length; i++) {
            final int idx = i;
            AGButton b = new AGButton(sx + i * (sw + 2), top + 4, sw, 16, Lang.tr("gui.section." + SECTIONS[i]), () -> {
                section = idx;
                rebuildWidgets();
            });
            b.selected = section == i;
            addRenderableWidget(b);
        }
        if (p == null) return;
        long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        // bottom action bar under the model
        int bx = left + 4, by = top + boxH - 24, bw = mw - 8;
        boolean active = d.active.containsKey(id);
        if (p.isRecovering(now)) {
            AGButton rev = new AGButton(bx, by, bw, 20, Lang.tr("gui.revive_item"), () -> send(ActionPacket.of(ActionPacket.Action.REVIVE_ITEM, id.toString())));
            rev.active = minecraft.player != null && minecraft.player.getInventory().countItem(ModItems.REVIVAL_CHARM.get()) > 0;
            addRenderableWidget(rev.accent(Theme.BAD));
        } else {
            addRenderableWidget(new AGButton(bx, by, bw, 20, Lang.tr(active ? "gui.recall" : "gui.summon"),
                    () -> send(ActionPacket.of(active ? ActionPacket.Action.RECALL : ActionPacket.Action.SUMMON, id.toString()))).accent(active ? Theme.MUTED : Theme.GOOD));
        }
        boolean inParty = d.party.contains(id);
        addRenderableWidget(new AGButton(bx, by - 22, bw / 2 - 1, 20, Lang.tr(inParty ? "gui.party_remove" : "gui.party_add"),
                () -> send(ActionPacket.of(inParty ? ActionPacket.Action.PARTY_REMOVE : ActionPacket.Action.PARTY_ADD, id.toString()))));
        addRenderableWidget(new AGButton(bx + bw / 2 + 1, by - 22, bw / 2 - 1, 20, p.mode.title(),
                () -> send(ActionPacket.of(ActionPacket.Action.SET_MODE, id.toString(), "", p.mode.next().ordinal()))));

        int cx = sx, cy = top + 24, cw = boxW - mw - 8;
        switch (SECTIONS[section]) {
            case "info" -> {
                int y = top + boxH - 24;
                if (com.animegacha.config.AGConfig.STAGES_ENABLED.get() && p.stage < Progression.STAGES - 1) {
                    AGButton asc = new AGButton(cx, y - 22, cw, 20, Lang.tr("gui.ascend").append(" → ").append(Lang.tr("stage.name." + (p.stage + 1))),
                            () -> send(ActionPacket.of(ActionPacket.Action.ASCEND, id.toString())));
                    asc.active = Progression.nextStageRequirements(d, p, c, stones()).stream().allMatch(Progression.Requirement::met);
                    addRenderableWidget(asc.accent(Theme.GOLD));
                }
                AGButton awaken = new AGButton(cx, y, cw / 2 - 2, 20,
                        p.awakening >= CharacterLeveling.MAX_AWAKENING ? Lang.tr("gui.awaken_max") : Lang.tr("gui.awaken", CharacterLeveling.awakenCost(p.awakening)),
                        () -> send(ActionPacket.of(ActionPacket.Action.AWAKEN, id.toString())));
                awaken.active = p.awakening < CharacterLeveling.MAX_AWAKENING && p.shards >= CharacterLeveling.awakenCost(p.awakening) && p.level >= CharacterLeveling.awakenLevel(p.awakening);
                addRenderableWidget(awaken.accent(Theme.GOLD));
                AGButton book = new AGButton(cx + cw / 2 + 2, y, cw / 2 - 2, 20, Lang.tr("gui.use_exp_book"),
                        () -> send(ActionPacket.of(ActionPacket.Action.USE_EXP_BOOK, id.toString())));
                book.active = p.level < CharacterLeveling.cap(p) && minecraft.player != null && (minecraft.player.getInventory().countItem(ModItems.EXP_BOOK.get()) > 0
                        || minecraft.player.getInventory().countItem(ModItems.GREATER_EXP_BOOK.get()) > 0);
                addRenderableWidget(book);
            }
            case "abilities" -> {
                int y = cy;
                for (InheritanceDefinition inh : c.inheritance) {
                    AbilityDefinition a = AGData.ABILITIES.get(inh.ability());
                    if (a == null) continue;
                    Component reason = InheritanceManager.check(d, c, inh);
                    boolean known = d.learnedAbilities.contains(inh.ability());
                    int rowY = y + 42;
                    AGButton b = new AGButton(cx + cw - 70, rowY + 2, 66, 14, Lang.tr(known ? "gui.learned" : "gui.learn"),
                            () -> send(ActionPacket.of(ActionPacket.Action.LEARN, id.toString(), inh.ability().toString(), 0)));
                    b.active = reason == null;
                    addRenderableWidget(b.accent(Theme.GOOD));
                    y += 22;
                }
            }
            case "gear" -> {
                for (int i = 0; i < CharacterProgress.EQUIP_SLOTS; i++) {
                    final int slot = i;
                    addRenderableWidget(new AGButton(cx + cw - 80, cy + 30 + i * 20, 76, 18, Lang.tr("gui.equip_held"),
                            () -> send(ActionPacket.of(ActionPacket.Action.EQUIP, id.toString(), "", slot))));
                }
            }
            case "costumes" -> {
                int y = cy + 42;
                for (CostumeDefinition cos : c.costumes) {
                    boolean unlocked = cos.id().equals("default") || p.unlockedCostumes.contains(cos.id())
                            || (p.bond >= cos.requiredBond() && p.awakening >= cos.requiredAwakening() && cos.shardCost() <= 0);
                    boolean sel = cos.id().equals(p.costume);
                    AGButton b = new AGButton(cx, y, cw / 2 - 4, 16, Component.translatable(c.translationBase() + ".costume." + cos.id()), () -> {
                        send(ActionPacket.of(ActionPacket.Action.COSTUME, id.toString(), cos.id(), 0));
                    });
                    b.selected = sel;
                    b.active = unlocked || (p.bond >= cos.requiredBond() && p.awakening >= cos.requiredAwakening() && p.shards >= cos.shardCost());
                    addRenderableWidget(b);
                    y += 18;
                }
                y += 14;
                for (FormDefinition f : c.forms) {
                    AGButton b = new AGButton(cx, y, cw / 2 - 4, 16, Component.translatable(c.translationBase() + ".form." + f.id()), () -> {
                        previewForm = f.id();
                        rebuildWidgets();
                    });
                    b.selected = f.id().equals(previewForm);
                    addRenderableWidget(b);
                    y += 18;
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (GuiUtil.inside(mx, my, left, top + 22, modelW(), boxH - 70)) {
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            yaw += (float) dx * 2F;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        tooltip = null;
        CharacterDefinition c = def();
        if (c == null) {
            GuiUtil.centered(g, font, Lang.tr("gui.unknown_character"), left + boxW / 2, top + boxH / 2, Theme.BAD);
            return;
        }
        PlayerData d = ClientData.DATA;
        CharacterProgress p = d.character(id);
        int mw = modelW();
        int rc = Theme.rarity(c.rarity);
        GuiUtil.glowPanel(g, left, top, mw, boxH, rc);
        g.fillGradient(left + 1, top + 22, left + mw - 1, top + boxH - 50, Theme.withAlpha(0xFF000000 | c.color, 0x40), 0x00000000);
        String costume = p == null ? "default" : p.costume;
        int modelScale = Math.max(30, Math.min(80, (boxH - 110) / 2));
        if (p != null || !c.hidden) {
            GuiUtil.renderEntity(g, left + mw / 2, top + boxH - 56, modelScale, yaw, GuiUtil.display(id, previewForm, costume));
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        GuiUtil.centered(g, font, Lang.tr("gui.drag_rotate"), left + mw / 2, top + 24, Theme.DIM);
        g.pose().popPose();

        int cx = left + mw + 4, cy = top + 24, cw = boxW - mw - 8;
        GuiUtil.panel(g, cx - 2, cy - 2, cw + 4, boxH - 22);
        GuiUtil.scaled(g, font, c.name(), cx + 2, cy + 2, rc, 1.3F);
        GuiUtil.stars(g, font, c.rarity, cx + 2, cy + 16);
        GuiUtil.text(g, font, c.animeName().copy().append(" · ").append(c.className()), cx + 2 + font.width("★".repeat(Math.max(0, c.rarity))) + 5, cy + 16, Theme.MUTED);
        int y = cy + 30;
        if (p == null) {
            GuiUtil.text(g, font, Lang.tr("gui.not_owned"), cx + 2, y, Theme.BAD);
            PlayerData pd = ClientData.DATA;
            GuiUtil.text(g, font, Lang.tr("gui.card.required_rank").append(": " + Progression.requiredRank(c).name()), cx + 2, y + 11,
                    Progression.rankAllows(pd.rank, c) ? Theme.GOOD : Theme.BAD);
            if (com.animegacha.config.AGConfig.TEAM_COST_ENABLED.get())
                GuiUtil.text(g, font, Lang.tr("gui.card.team_cost").append(": " + Progression.teamCost(c)), cx + cw / 2, y + 11, Theme.TEXT);
            GuiUtil.wrapped(g, font, c.bio(), cx + 2, y + 25, cw - 6, Theme.MUTED);
            return;
        }
        long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        switch (SECTIONS[section]) {
            case "info" -> {
                int half = cw / 2;
                GuiUtil.text(g, font, Lang.tr("gui.char_level", p.level, p.awakening), cx + 2, y, Theme.TEXT);
                GuiUtil.text(g, font, Lang.tr("gui.card.stage").append(": ").append(Lang.tr("stage.name." + p.stage)).append(" (")
                        .append(Lang.tr("gui.card.level_cap", CharacterLeveling.cap(p))).append(")"), cx + half, y, Theme.GOLD);
                y += 10;
                GuiUtil.bar(g, cx + 2, y, cw - 8, 4, p.level >= CharacterLeveling.cap(p) ? 1 : p.exp / (double) CharacterLeveling.needed(p.level, c.rarity), Theme.ACCENT);
                y += 8;
                GuiUtil.text(g, font, Lang.tr("gui.shards", p.shards), cx + 2, y, Theme.GOLD);
                if (p.awakening < CharacterLeveling.MAX_AWAKENING)
                    GuiUtil.text(g, font, Lang.tr("gui.awaken_req", CharacterLeveling.awakenCost(p.awakening), CharacterLeveling.awakenLevel(p.awakening)), cx + half, y, Theme.MUTED);
                y += 12;
                // requirements & team
                Rank req = Progression.requiredRank(c);
                boolean rankOk = Progression.rankAllows(d.rank, c);
                GuiUtil.text(g, font, Lang.tr("gui.card.required_rank").append(": " + req.name()), cx + 2, y, rankOk ? Theme.GOOD : Theme.BAD);
                if (com.animegacha.config.AGConfig.TEAM_COST_ENABLED.get())
                    GuiUtil.text(g, font, Lang.tr("gui.card.team_cost").append(": " + Progression.teamCost(c)), cx + half, y, Theme.TEXT);
                y += 10;
                if (Progression.sealed(d.rank, c)) {
                    GuiUtil.text(g, font, Lang.tr("gui.sealed", Progression.highestAllowedRarity(d.rank), req.name()), cx + 2, y, Theme.BAD);
                    y += 10;
                }
                // effective stats (same formula as the server)
                double[] st = Progression.cardStats(c, p.level, p.awakening, d.rank);
                CharacterStats s = CharacterStats.at(c.baseStats, c.growth, p.level, p.awakening);
                int power = Progression.power(st[0], st[1], st[2], st[3]);
                GuiUtil.text(g, font, Lang.tr("gui.card.power").append(": "), cx + 2, y, Theme.MUTED);
                g.drawString(font, String.valueOf(power), cx + 2 + font.width(Lang.tr("gui.card.power").append(": ")), y, Theme.rarity(c.rarity), false);
                GuiUtil.text(g, font, Lang.tr("gui.card.class").append(": ").append(c.className()), cx + half, y, Theme.TEXT);
                y += 11;
                int third = cw / 3;
                stat2(g, cx + 2, y, "gui.card.health", st[0]);
                stat2(g, cx + third, y, "gui.card.damage", st[1]);
                stat2(g, cx + 2 * third, y, "gui.card.defense", st[2]);
                y += 10;
                stat2(g, cx + 2, y, "gui.card.magic", st[3]);
                stat2(g, cx + third, y, "stat.speed", s.speed());
                GuiUtil.clipped(g, font, Lang.tr("gui.kills", p.kills), cx + 2 * third, y, third - 4, Theme.MUTED);
                y += 10;
                if (p.level >= Progression.FINAL_LEVEL) {
                    GuiUtil.text(g, font, Lang.tr("gui.final_boost"), cx + 2, y, Theme.GOLD);
                    y += 10;
                }
                if (p.isRecovering(now)) {
                    GuiUtil.text(g, font, Lang.tr("gui.recovering", (p.recoveryUntil - now) / 20), cx + 2, y, Theme.BAD);
                    y += 10;
                }
                // next stage conditions
                y += 2;
                if (com.animegacha.config.AGConfig.STAGES_ENABLED.get()) {
                    if (p.stage >= Progression.STAGES - 1) {
                        GuiUtil.text(g, font, Lang.tr("gui.card.max_stage"), cx + 2, y, Theme.GOLD);
                        y += 10;
                    } else {
                        GuiUtil.text(g, font, Lang.tr("gui.card.next_stage", Lang.tr("stage.name." + (p.stage + 1))), cx + 2, y, Theme.ACCENT);
                        y += 10;
                        int col = 0;
                        int limit = top + boxH - 24 - 24 - 9;
                        java.util.List<Progression.Requirement> reqs = Progression.nextStageRequirements(d, p, c, stones());
                        if (y + ((reqs.size() + 1) / 2 - 1) * 10 > limit) {
                            // not enough room: one summary line, details in the tooltip
                            long met = reqs.stream().filter(Progression.Requirement::met).count();
                            GuiUtil.text(g, font, Component.literal(met + "/" + reqs.size() + " ✔"), cx + 2, y, met == reqs.size() ? Theme.GOOD : Theme.MUTED);
                            if (GuiUtil.inside(mx, my, cx, y - 10, cw, 20)) {
                                MutableComponent tip = Component.empty();
                                for (Progression.Requirement r : reqs) tip.append((r.met() ? "✔ " : "✘ ")).append(Lang.tr(r.key(), r.args())).append("\n");
                                tooltip = tip;
                            }
                            y += 10;
                            reqs = java.util.List.of();
                        }
                        for (Progression.Requirement r : reqs) {
                            Component line = Component.literal(r.met() ? "✔ " : "✘ ").append(Lang.tr(r.key(), r.args()));
                            GuiUtil.clipped(g, font, line, cx + 2 + col * half, y, half - 4, r.met() ? Theme.GOOD : Theme.MUTED);
                            if (++col == 2) {
                                col = 0;
                                y += 10;
                            }
                        }
                        if (col != 0) y += 10;
                    }
                }
                int bottom = top + boxH - 24 - (com.animegacha.config.AGConfig.STAGES_ENABLED.get() && p.stage < Progression.STAGES - 1 ? 24 : 2);
                if (y + 20 < bottom) {
                    y += 3;
                    int maxLines = (bottom - y) / 9;
                    var lines = font.split(c.bio(), cw - 6);
                    for (int i = 0; i < Math.min(maxLines, lines.size()); i++) g.drawString(font, lines.get(i), cx + 2, y + i * 9, Theme.MUTED, false);
                }
            }
            case "abilities" -> {
                // inheritance list first (buttons are created in build() at matching rows)
                if (!c.inheritance.isEmpty()) GuiUtil.text(g, font, Lang.tr("gui.inheritance"), cx + 2, y, Theme.ACCENT);
                int iy = c.inheritance.isEmpty() ? y - 4 : cy + 42;
                for (InheritanceDefinition inh : c.inheritance) {
                    AbilityDefinition a = AGData.ABILITIES.get(inh.ability());
                    if (a == null) continue;
                    Component reason = InheritanceManager.check(d, c, inh);
                    int rowY = iy;
                    g.fill(cx + 2, rowY - 1, cx + cw - 74, rowY + 19, Theme.PANEL_HI);
                    GuiUtil.text(g, font, a.name(), cx + 4, rowY, Theme.TEXT);
                    GuiUtil.text(g, font, reason == null ? Lang.tr("gui.learnable") : reason, cx + 4, rowY + 9, reason == null ? Theme.GOOD : Theme.MUTED);
                    iy += 22;
                }
                y = iy + 4;
                GuiUtil.text(g, font, Lang.tr("gui.abilities"), cx + 2, y, Theme.ACCENT);
                y += 12;
                for (ResourceLocation aid : c.allActiveAbilities()) y = ability(g, cx + 2, y, cw - 6, aid, mx, my, false);
                for (ResourceLocation aid : c.passives) y = ability(g, cx + 2, y, cw - 6, aid, mx, my, true);
            }
            case "gear" -> {
                for (int i = 0; i < CharacterProgress.EQUIP_SLOTS; i++) {
                    int sy = y - 1 + i * 20;
                    g.fill(cx + 2, sy, cx + 22, sy + 20, Theme.PANEL_HI);
                    g.renderOutline(cx + 2, sy, 20, 20, Theme.BORDER);
                    ItemStack st = p.equipment[i];
                    if (st != null && !st.isEmpty()) {
                        g.renderItem(st, cx + 4, sy + 2);
                        g.renderItemDecorations(font, st, cx + 4, sy + 2);
                        GuiUtil.clipped(g, font, st.getHoverName(), cx + 26, sy + 6, cw - 112, Theme.TEXT);
                    } else {
                        GuiUtil.text(g, font, Lang.tr("gui.slot." + i), cx + 26, sy + 6, Theme.DIM);
                    }
                }
                GuiUtil.wrapped(g, font, Lang.tr("gui.gear_hint"), cx + 2, y + 6 * 20 + 1, cw - 6, Theme.MUTED);
            }
            case "costumes" -> {
                GuiUtil.text(g, font, Lang.tr("gui.costumes"), cx + 2, y, Theme.ACCENT);
                int cyy = y + 12;
                for (CostumeDefinition cos : c.costumes) {
                    String req = cos.id().equals("default") ? "" : Lang.tr("gui.costume_req", cos.shardCost(), cos.requiredBond(), cos.requiredAwakening()).getString();
                    GuiUtil.clipped(g, font, Component.literal(req), cx + cw / 2 + 2, cyy + 4, cw / 2 - 6, Theme.MUTED);
                    cyy += 18;
                }
                GuiUtil.text(g, font, Lang.tr("gui.forms"), cx + 2, cyy + 2, Theme.ACCENT);
                cyy += 14;
                for (FormDefinition f : c.forms) {
                    if (!f.isBase()) GuiUtil.clipped(g, font, Lang.tr("gui.form_info", f.durationTicks() / 20, f.cooldownTicks() / 20), cx + cw / 2 + 2, cyy + 4, cw / 2 - 6, Theme.MUTED);
                    cyy += 18;
                }
            }
            case "bond" -> {
                GuiUtil.text(g, font, Lang.tr("gui.bond_level", p.bond, BondManager.MAX_BOND), cx + 2, y, Theme.TEXT);
                y += 10;
                GuiUtil.bar(g, cx + 2, y, cw - 8, 4, p.bond >= BondManager.MAX_BOND ? 1 : p.bondExp / (double) BondManager.needed(p.bond), 0xFFE07AB8);
                y += 10;
                GuiUtil.wrapped(g, font, Lang.tr("gui.bond_hint"), cx + 2, y, cw - 6, Theme.MUTED);
                y += 30;
                int stories = BondManager.unlockedStories(c, p.bond);
                for (int i = 0; i < c.stories; i++) {
                    if (i < stories) {
                        GuiUtil.text(g, font, Lang.tr("gui.story", i + 1), cx + 2, y, Theme.GOLD);
                        y += 10;
                        y = GuiUtil.wrapped(g, font, Component.translatable(c.translationBase() + ".story." + (i + 1)), cx + 2, y, cw - 6, Theme.TEXT) + 4;
                    } else {
                        GuiUtil.text(g, font, Lang.tr("gui.story_locked", i + 1, BondManager.STORY_BONDS[Math.min(i, BondManager.STORY_BONDS.length - 1)]), cx + 2, y, Theme.DIM);
                        y += 12;
                    }
                }
            }
            default -> {
            }
        }
    }

    private void stat2(GuiGraphics g, int x, int y, String key, double v) {
        int lw = GuiUtil.clipped(g, font, Lang.tr(key), x, y, 50, Theme.MUTED);
        g.drawString(font, String.format("%.1f", v), x + Math.max(lw + 4, 40), y, Theme.TEXT, false);
    }

    private int stones() {
        return minecraft == null || minecraft.player == null ? 0 : minecraft.player.getInventory().countItem(ModItems.ASCENSION_STONE.get());
    }

    private int stat(GuiGraphics g, int x, int y, String key, double v) {
        GuiUtil.text(g, font, Lang.tr(key), x, y, Theme.MUTED);
        g.drawString(font, String.format("%.1f", v), x + 80, y, Theme.TEXT, false);
        return y + 10;
    }

    private int ability(GuiGraphics g, int x, int y, int w, ResourceLocation aid, int mx, int my, boolean passive) {
        AbilityDefinition a = AGData.ABILITIES.get(aid);
        if (a == null) return y;
        int col = 0xFF000000 | a.iconColor;
        g.fill(x, y, x + 8, y + 8, col);
        Component label = a.name().copy();
        if (a.ultimate) label = label.copy().append(" ★");
        if (passive) label = label.copy().append(" ").append(Lang.tr("gui.passive"));
        CharacterDefinition c = def();
        CharacterProgress p = ClientData.DATA.character(id);
        boolean unlocked = c == null || p == null || Progression.abilityUnlocked(c, aid, p.level, ClientData.DATA.rank, Progression.sealed(ClientData.DATA.rank, c));
        int lw = GuiUtil.clipped(g, font, label, x + 12, y, unlocked ? w - 14 : w / 2, unlocked ? (a.ultimate ? Theme.GOLD : Theme.TEXT) : Theme.DIM);
        if (!unlocked && c != null) {
            int lvl = Progression.unlockLevel(c, aid);
            Rank rr = Progression.abilityRank(c, aid);
            Component why;
            if (p.level < lvl) why = Lang.tr("gui.unlock_level", lvl);
            else if (!ClientData.DATA.rank.atLeast(rr)) why = Lang.tr("gui.unlock_rank", rr.name());
            else if (Progression.sealed(ClientData.DATA.rank, c)) why = Lang.tr("gui.locked_rank", Progression.requiredRank(c).name());
            else why = Lang.tr("gui.form_req", Progression.FORM_LEVEL, com.animegacha.config.AGConfig.FORM_RANK.get());
            GuiUtil.clipped(g, font, Component.literal("— ").append(why), x + 12 + lw + 6, y, w - lw - 20, Theme.MUTED);
        }
        if (GuiUtil.inside(mx, my, x, y, w, 10)) tooltip = a.description();
        return y + 11;
    }

    @Override
    protected void renderOverlay(GuiGraphics g, int mx, int my, float pt) {
        if (tooltip != null) g.renderTooltip(font, font.split(tooltip, 220), mx, my);
    }
}

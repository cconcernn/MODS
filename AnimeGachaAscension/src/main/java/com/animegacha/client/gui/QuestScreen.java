package com.animegacha.client.gui;

import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.client.ClientData;
import com.animegacha.data.AGData;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.quest.QuestDefinition;
import com.animegacha.quest.QuestManager;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Quest log: categories, quest list with progress, details with objectives and rewards, claim button. */
public class QuestScreen extends AGScreen {
    private static String category = "";
    private static ResourceLocation selected;
    private int scroll;
    private final List<QuestDefinition> shown = new ArrayList<>();

    public QuestScreen() {
        super(4);
    }

    private int listW() {
        return Math.max(140, boxW * 2 / 5);
    }

    private boolean visible(PlayerData d, QuestDefinition q) {
        PlayerData.QuestState st = d.quests.get(q.id);
        if (st != null) return true;
        return QuestManager.requirementsMet(d, q);
    }

    @Override
    protected void build() {
        PlayerData d = ClientData.DATA;
        Set<String> cats = new LinkedHashSet<>();
        cats.add("");
        List<QuestDefinition> all = new ArrayList<>(AGData.QUESTS.values());
        all.sort(Comparator.comparing((QuestDefinition q) -> q.category).thenComparingInt(q -> q.order).thenComparing(q -> q.id.toString()));
        for (QuestDefinition q : all) if (visible(d, q)) cats.add(q.category);
        if (!cats.contains(category)) category = "";
        int cx = left + 4, cw = Math.min(70, (boxW - 8) / cats.size() - 2), i = 0;
        for (String c : cats) {
            AGButton b = new AGButton(cx + i * (cw + 2), top + 4, cw, 16, Lang.tr("quest.category." + (c.isEmpty() ? "all" : c)), () -> {
                category = c;
                scroll = 0;
                rebuildWidgets();
            });
            b.selected = c.equals(category);
            addRenderableWidget(b);
            i++;
        }
        shown.clear();
        for (QuestDefinition q : all) {
            if (!visible(d, q)) continue;
            if (!category.isEmpty() && !category.equals(q.category)) continue;
            shown.add(q);
        }
        // claimable first, then active, then claimed
        shown.sort(Comparator.comparingInt((QuestDefinition q) -> order(d, q)));
        if (selected == null || shown.stream().noneMatch(q -> q.id.equals(selected))) selected = shown.isEmpty() ? null : shown.get(0).id;
        int rows = rows();
        scroll = Math.max(0, Math.min(scroll, shown.size() - rows));
        for (int r = 0; r < Math.min(rows, shown.size() - scroll); r++) {
            QuestDefinition q = shown.get(r + scroll);
            AGButton b = new AGButton(left + 4, top + 24 + r * 22, listW() - 8, 20, q.title(), () -> {
                selected = q.id;
                rebuildWidgets();
            });
            b.selected = q.id.equals(selected);
            PlayerData.QuestState st = d.quests.get(q.id);
            if (st != null && st.status == 1) b.accent(Theme.GOLD);
            else if (st != null && st.status == 2) b.accent(Theme.DIM);
            addRenderableWidget(b);
        }
        QuestDefinition q = AGData.QUESTS.get(selected);
        if (q != null) {
            PlayerData.QuestState st = d.quests.get(q.id);
            AGButton claim = new AGButton(left + listW() + 4, top + boxH - 24, boxW - listW() - 8, 20, Lang.tr("gui.claim"),
                    () -> send(ActionPacket.of(ActionPacket.Action.CLAIM_QUEST, q.id.toString())));
            claim.active = st != null && (st.status == 1 || (st.status == 0 && hasCollectOnly(q)));
            addRenderableWidget(claim.accent(Theme.GOLD));
        }
    }

    private static boolean hasCollectOnly(QuestDefinition q) {
        for (QuestDefinition.Objective o : q.objectives) if (!o.type().equals("collect")) return false;
        return !q.objectives.isEmpty();
    }

    private int rows() {
        return Math.max(1, (boxH - 28) / 22);
    }

    private static int order(PlayerData d, QuestDefinition q) {
        PlayerData.QuestState st = d.quests.get(q.id);
        if (st == null) return 2;
        return switch (st.status) {
            case 1 -> 0;
            case 0 -> 1;
            default -> 3;
        };
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(Math.max(0, shown.size() - rows()), scroll - (int) Math.signum(delta)));
        rebuildWidgets();
        return true;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        PlayerData d = ClientData.DATA;
        GuiUtil.panel(g, left, top + 22, listW(), boxH - 22);
        int dx = left + listW() + 4, dw = boxW - listW() - 8;
        GuiUtil.panel(g, dx - 2, top + 22, dw + 4, boxH - 22);
        if (shown.isEmpty()) GuiUtil.centered(g, font, Lang.tr("gui.no_quests"), left + listW() / 2, top + boxH / 2, Theme.MUTED);
        QuestDefinition q = AGData.QUESTS.get(selected);
        if (q == null) return;
        PlayerData.QuestState st = d.quests.get(q.id);
        int y = top + 28;
        GuiUtil.scaled(g, font, q.title(), dx + 2, y, Theme.TEXT, Math.max(0.8F, Math.min(1.2F, (dw - 6) / (float) Math.max(1, font.width(q.title())))));
        y += 14;
        Component status = st == null ? Lang.tr("quest.status.locked") : Lang.tr("quest.status." + st.status);
        GuiUtil.text(g, font, status, dx + 2, y, st == null ? Theme.DIM : st.status == 1 ? Theme.GOLD : st.status == 2 ? Theme.GOOD : Theme.ACCENT);
        y += 12;
        y = GuiUtil.wrapped(g, font, q.description(), dx + 2, y, dw - 4, Theme.MUTED) + 6;
        GuiUtil.text(g, font, Lang.tr("gui.objectives"), dx + 2, y, Theme.ACCENT);
        y += 11;
        for (int i = 0; i < q.objectives.size(); i++) {
            QuestDefinition.Objective o = q.objectives.get(i);
            int prog = st == null || st.progress == null || i >= st.progress.length ? 0 : st.progress[i];
            if (st != null && st.status >= 1) prog = o.count();
            Component text = Lang.tr("objective." + o.type(), targetName(o.target()), o.count());
            y = GuiUtil.wrapped(g, font, text, dx + 2, y, dw - 50, Theme.TEXT);
            String p = Math.min(prog, o.count()) + "/" + o.count();
            g.drawString(font, p, dx + dw - 2 - font.width(p), y - 9, Theme.MUTED, false);
            GuiUtil.bar(g, dx + 2, y, dw - 6, 3, prog / (double) Math.max(1, o.count()), prog >= o.count() ? Theme.GOOD : Theme.ACCENT);
            y += 7;
        }
        y += 4;
        GuiUtil.text(g, font, Lang.tr("gui.rewards"), dx + 2, y, Theme.ACCENT);
        y += 11;
        List<Component> rewards = new ArrayList<>();
        if (q.rewardExp > 0) rewards.add(Lang.tr("reward.exp", q.rewardExp));
        if (q.rewardCrystals > 0) rewards.add(Lang.tr("reward.crystals", q.rewardCrystals));
        if (q.rewardSkillPoints > 0) rewards.add(Lang.tr("reward.skill_points", q.rewardSkillPoints));
        if (q.rewardStatPoints > 0) rewards.add(Lang.tr("reward.stat_points", q.rewardStatPoints));
        if (q.rewardSeals > 0) rewards.add(Lang.tr("reward.seals", q.rewardSeals));
        if (q.rewardCharExp > 0) rewards.add(Lang.tr("reward.char_exp", q.rewardCharExp));
        for (Map.Entry<ResourceLocation, Integer> e : q.rewardShards.entrySet()) {
            CharacterDefinition c = AGData.CHARACTERS.get(e.getKey());
            rewards.add(Lang.tr("reward.shards", e.getValue(), c == null ? Component.literal(e.getKey().getPath()) : c.name()));
        }
        if (q.rewardActiveShards > 0) rewards.add(Lang.tr("reward.active_shards", q.rewardActiveShards));
        for (QuestDefinition.ItemReward it : q.rewardItems)
            rewards.add(Component.literal(it.count() + "x ").append(Component.translatable(net.minecraft.Util.makeDescriptionId("item", it.item()))));
        if (q.rewardRank != null && !q.rewardRank.isEmpty()) rewards.add(Lang.tr("reward.rank", q.rewardRank));
        if (q.rewardBond > 0) rewards.add(Lang.tr("reward.bond", q.rewardBond));
        for (Component c : rewards) {
            if (y > top + boxH - 36) break;
            GuiUtil.text(g, font, Component.literal("• ").append(c), dx + 4, y, Theme.GOOD);
            y += 10;
        }
        if (q.repeatable) GuiUtil.text(g, font, Lang.tr("gui.repeatable", q.cooldownTicks / 1200), dx + 2, top + boxH - 36, Theme.DIM);
    }

    private static Component targetName(String target) {
        if (target == null || target.isEmpty() || target.equals("any")) return Lang.tr("objective.any");
        if (target.equals("any_hostile") || target.equals("elite") || target.equals("boss")) return Lang.tr("objective.target." + target);
        if (target.startsWith("#")) return Component.literal(target);
        ResourceLocation rl = ResourceLocation.tryParse(target);
        if (rl == null) return Component.literal(target);
        CharacterDefinition c = AGData.CHARACTERS.get(rl);
        if (c != null) return c.name();
        var ab = AGData.ABILITIES.get(rl);
        if (ab != null) return ab.name();
        var et = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(rl);
        if (et != null && net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(rl)) return et.getDescription();
        if (net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(rl)) return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(rl).getDescription();
        return Component.literal(rl.getPath().replace('_', ' '));
    }
}

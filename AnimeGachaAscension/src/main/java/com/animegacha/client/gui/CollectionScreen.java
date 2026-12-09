package com.animegacha.client.gui;

import com.animegacha.capability.PlayerData;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.progression.CharacterProgress;
import com.animegacha.character.progression.Progression;
import com.animegacha.client.ClientData;
import com.animegacha.data.AGData;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.util.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Character collection with filters (anime, rarity, class, gender, ownership, sort) and party bar. */
public class CollectionScreen extends AGScreen {
    private static String anime = "";
    private static int rarity = 0;
    private static String cls = "";
    private static String gender = "";
    private static int owned = 0; // 0 all, 1 owned, 2 missing
    private static int sort = 0;  // 0 rarity, 1 level, 2 name, 3 bond
    private int scroll;
    private final List<CharacterDefinition> shown = new ArrayList<>();
    private int cardW = 62, cardH = 84, cols = 1, gridX, gridY, gridRows = 1;

    public CollectionScreen() {
        super(1);
    }

    @Override
    protected void build() {
        PlayerData d = ClientData.DATA;
        List<String> animes = new ArrayList<>(List.of(""));
        Set<String> classes = new LinkedHashSet<>(), genders = new LinkedHashSet<>();
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            if (c.hidden) continue;
            if (!animes.contains(c.anime)) animes.add(c.anime);
            classes.add(c.combatClass);
            genders.add(c.gender);
        }
        List<String> classList = new ArrayList<>(List.of(""));
        classList.addAll(classes);
        List<String> genderList = new ArrayList<>(List.of(""));
        genderList.addAll(genders);
        int fx = left + 4, fy = top + 4, fw = (boxW - 8) / 6 - 2;
        addRenderableWidget(new AGButton(fx, fy, fw, 16, anime.isEmpty() ? Lang.tr("gui.filter.anime_all") : Component.translatable("anime.animegacha." + anime),
                () -> { anime = next(animes, anime); scroll = 0; rebuildWidgets(); }));
        addRenderableWidget(new AGButton(fx + (fw + 2), fy, fw, 16, rarity == 0 ? Lang.tr("gui.filter.rarity_all") : Component.literal(rarity + "★"),
                () -> { rarity = rarity >= 6 ? 0 : (rarity == 0 ? 2 : rarity + 1); scroll = 0; rebuildWidgets(); }));
        addRenderableWidget(new AGButton(fx + 2 * (fw + 2), fy, fw, 16, cls.isEmpty() ? Lang.tr("gui.filter.class_all") : Component.translatable("class.animegacha." + cls),
                () -> { cls = next(classList, cls); scroll = 0; rebuildWidgets(); }));
        addRenderableWidget(new AGButton(fx + 3 * (fw + 2), fy, fw, 16, gender.isEmpty() ? Lang.tr("gui.filter.gender_all") : Lang.tr("gui.gender." + gender),
                () -> { gender = next(genderList, gender); scroll = 0; rebuildWidgets(); }));
        addRenderableWidget(new AGButton(fx + 4 * (fw + 2), fy, fw, 16, Lang.tr("gui.filter.owned." + owned),
                () -> { owned = (owned + 1) % 3; scroll = 0; rebuildWidgets(); }));
        addRenderableWidget(new AGButton(fx + 5 * (fw + 2), fy, fw, 16, Lang.tr("gui.sort." + sort),
                () -> { sort = (sort + 1) % 4; rebuildWidgets(); }));

        shown.clear();
        for (CharacterDefinition c : AGData.CHARACTERS.values()) {
            if (c.hidden) continue;
            CharacterProgress p = d.character(c.id);
            if (!anime.isEmpty() && !anime.equals(c.anime)) continue;
            if (rarity != 0 && c.rarity != rarity) continue;
            if (!cls.isEmpty() && !cls.equals(c.combatClass)) continue;
            if (!gender.isEmpty() && !gender.equals(c.gender)) continue;
            if (owned == 1 && p == null) continue;
            if (owned == 2 && p != null) continue;
            shown.add(c);
        }
        Comparator<CharacterDefinition> cmp = switch (sort) {
            case 1 -> Comparator.comparingInt((CharacterDefinition c) -> -lvl(d, c));
            case 2 -> Comparator.comparing((CharacterDefinition c) -> c.name().getString());
            case 3 -> Comparator.comparingInt((CharacterDefinition c) -> -bond(d, c));
            default -> Comparator.comparingInt((CharacterDefinition c) -> -c.rarity);
        };
        shown.sort(cmp.thenComparing((CharacterDefinition c) -> d.character(c.id) == null).thenComparing(c -> c.id.toString()));

        // layout: grid + party bar at the bottom
        gridX = left + 4;
        gridY = top + 24;
        int gridH = boxH - 24 - 34;
        cols = Math.max(1, (boxW - 8) / (cardW + 4));
        gridRows = Math.max(1, gridH / (cardH + 4));
        int maxScroll = Math.max(0, (shown.size() + cols - 1) / cols - gridRows);
        scroll = Math.min(scroll, maxScroll);

        int by = top + boxH - 26;
        int bw = 90;
        addRenderableWidget(new AGButton(left + boxW - 2 * (bw + 4), by, bw, 20, Lang.tr("gui.summon_party"),
                () -> send(ActionPacket.of(ActionPacket.Action.SUMMON_PARTY))).accent(Theme.GOOD));
        addRenderableWidget(new AGButton(left + boxW - (bw + 4), by, bw, 20, Lang.tr("gui.recall_all"),
                () -> send(ActionPacket.of(ActionPacket.Action.RECALL_ALL))));
    }

    private static int lvl(PlayerData d, CharacterDefinition c) {
        CharacterProgress p = d.character(c.id);
        return p == null ? -1 : p.level;
    }

    private static int bond(PlayerData d, CharacterDefinition c) {
        CharacterProgress p = d.character(c.id);
        return p == null ? -1 : p.bond * 100000 + p.bondExp;
    }

    private static String next(List<String> list, String cur) {
        int i = list.indexOf(cur);
        return list.get((i + 1) % list.size());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int maxScroll = Math.max(0, (shown.size() + cols - 1) / cols - gridRows);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        CharacterDefinition c = cardAt(mx, my);
        if (c != null) {
            Minecraft.getInstance().setScreen(new CharacterScreen(this, c.id));
            return true;
        }
        return false;
    }

    private CharacterDefinition cardAt(double mx, double my) {
        for (int r = 0; r < gridRows; r++) {
            for (int col = 0; col < cols; col++) {
                int idx = (r + scroll) * cols + col;
                if (idx >= shown.size()) return null;
                int x = gridX + col * (cardW + 4), y = gridY + r * (cardH + 4);
                if (GuiUtil.inside(mx, my, x, y, cardW, cardH)) return shown.get(idx);
            }
        }
        return null;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        PlayerData d = ClientData.DATA;
        long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        if (shown.isEmpty()) GuiUtil.centered(g, font, Lang.tr("gui.no_characters"), left + boxW / 2, top + boxH / 2 - 20, Theme.MUTED);
        for (int r = 0; r < gridRows; r++) {
            for (int col = 0; col < cols; col++) {
                int idx = (r + scroll) * cols + col;
                if (idx >= shown.size()) break;
                CharacterDefinition c = shown.get(idx);
                CharacterProgress p = d.character(c.id);
                int x = gridX + col * (cardW + 4), y = gridY + r * (cardH + 4);
                boolean hover = GuiUtil.inside(mx, my, x, y, cardW, cardH);
                int rc = Theme.rarity(c.rarity);
                g.fill(x, y, x + cardW, y + cardH, hover ? Theme.PANEL_HI : Theme.PANEL);
                g.fillGradient(x + 1, y + 1, x + cardW - 1, y + cardH - 20, Theme.withAlpha(rc, p == null ? 0x18 : 0x40), 0x00000000);
                g.renderOutline(x, y, cardW, cardH, p == null ? Theme.BORDER : rc);
                if (p != null) {
                    GuiUtil.renderEntity(g, x + cardW / 2, y + cardH - 22, 26, hover ? (ticks + pt) * 3 % 360 : 20F, GuiUtil.display(c.id, "base", p.costume));
                } else {
                    GuiUtil.centered(g, font, Component.literal("?"), x + cardW / 2, y + 26, Theme.DIM);
                }
                g.fill(x + 1, y + cardH - 20, x + cardW - 1, y + cardH - 1, 0xC0000000);
                String name = font.plainSubstrByWidth(c.name().getString(), cardW - 4);
                g.drawString(font, name, x + 2, y + cardH - 19, p == null ? Theme.MUTED : Theme.TEXT, false);
                g.drawString(font, "★" + c.rarity, x + 2, y + cardH - 9, rc, false);
                if (p != null) {
                    String lv = "Lv" + p.level;
                    g.drawString(font, lv, x + cardW - 2 - font.width(lv), y + cardH - 9, Theme.MUTED, false);
                    if (d.party.contains(c.id)) g.fill(x + cardW - 6, y + 2, x + cardW - 2, y + 6, Theme.ACCENT);
                    if (d.active.containsKey(c.id)) g.fill(x + cardW - 12, y + 2, x + cardW - 8, y + 6, Theme.GOOD);
                    if (p.isRecovering(now)) g.fill(x + 2, y + 2, x + 6, y + 6, Theme.BAD);
                }
                if (!Progression.rankAllows(d.rank, c)) {
                    // rank requirement badge: the character stays in the collection, it is only locked or sealed
                    String need = Progression.requiredRank(c).name();
                    boolean sealed = com.animegacha.config.AGConfig.RANK_LOCK_MODE.get() == com.animegacha.config.AGConfig.RankLockMode.SEAL;
                    int bw = font.width(need) + 4;
                    g.fill(x + 2, y + 9, x + 2 + bw, y + 19, sealed ? 0xC0806020 : 0xC0802020);
                    g.drawString(font, need, x + 4, y + 10, Theme.TEXT, false);
                }
            }
        }
        // party bar
        int py = top + boxH - 28;
        GuiUtil.panel(g, left, py - 2, boxW - 2 * 94 - 4, 28);
        GuiUtil.text(g, font, Lang.tr("gui.party"), left + 4, py + 2, Theme.MUTED);
        int x = left + 4 + font.width(Lang.tr("gui.party")) + 6;
        int barEnd = left + boxW - 2 * 94 - 8;
        for (ResourceLocation id : d.party) {
            CharacterDefinition c = AGData.CHARACTERS.get(id);
            if (c == null || x >= barEnd) continue;
            int col = d.active.containsKey(id) ? Theme.GOOD : Theme.TEXT;
            x += GuiUtil.clipped(g, font, c.name(), x, py + 2, barEnd - x, col) + 8;
        }
        Component count = Lang.tr("gui.collection_count", d.collection.size(), (int) AGData.CHARACTERS.values().stream().filter(c -> !c.hidden).count());
        GuiUtil.text(g, font, count, left + 4, py + 13, Theme.DIM);
        if (com.animegacha.config.AGConfig.TEAM_COST_ENABLED.get())
            GuiUtil.text(g, font, Lang.tr("gui.card.team", Progression.usedCapacity(d), Progression.capacity(d.rank)), left + 12 + font.width(count), py + 13, Theme.MUTED);
    }

    @Override
    protected void renderOverlay(GuiGraphics g, int mx, int my, float pt) {
        CharacterDefinition c = cardAt(mx, my);
        if (c != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(c.name().copy().withStyle(s -> s.withColor(Theme.rarity(c.rarity))));
            lines.add(c.animeName());
            lines.add(c.className());
            PlayerData d = ClientData.DATA;
            boolean ok = Progression.rankAllows(d.rank, c);
            lines.add(Lang.tr("gui.card.required_rank").append(": " + Progression.requiredRank(c).name())
                    .withStyle(s -> s.withColor(ok ? Theme.GOOD : Theme.BAD)));
            if (com.animegacha.config.AGConfig.TEAM_COST_ENABLED.get())
                lines.add(Lang.tr("gui.card.team_cost").append(": " + Progression.teamCost(c)).withStyle(s -> s.withColor(Theme.MUTED)));
            g.renderComponentTooltip(font, lines, mx, my);
        }
    }
}

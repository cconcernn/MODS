package com.animegacha.client.gui;

import com.animegacha.capability.PlayerData;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.client.ClientData;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.gacha.GachaService;
import com.animegacha.gacha.banner.BannerDefinition;
import com.animegacha.network.packets.ActionPacket;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Summoning: banner list, featured character, rates, pity counters, possible rewards, target system, history. */
public class GachaScreen extends AGScreen {
    private static ResourceLocation selected;
    private static boolean showHistory;
    private int bannerScroll;
    private int poolScroll;
    private List<BannerDefinition> banners = List.of();

    public GachaScreen() {
        super(0);
    }

    private BannerDefinition banner() {
        return AGData.BANNERS.get(selected);
    }

    @Override
    protected void build() {
        banners = new ArrayList<>();
        for (BannerDefinition b : AGData.BANNERS.values()) if (b.enabled && !GachaService.pool(b).isEmpty()) banners.add(b);
        banners.sort(Comparator.comparingInt((BannerDefinition b) -> b.order).thenComparing(b -> b.id.toString()));
        PlayerData d = ClientData.DATA;
        if (selected == null || AGData.BANNERS.get(selected) == null) {
            selected = d.lastBanner != null && AGData.BANNERS.get(d.lastBanner) != null ? d.lastBanner : (banners.isEmpty() ? null : banners.get(0).id);
        }
        int listW = Math.max(90, boxW / 5);
        int rows = Math.max(1, (boxH - 20) / 20);
        bannerScroll = Math.max(0, Math.min(bannerScroll, banners.size() - rows));
        for (int i = 0; i < Math.min(rows, banners.size() - bannerScroll); i++) {
            BannerDefinition b = banners.get(i + bannerScroll);
            AGButton btn = new AGButton(left + 4, top + 4 + i * 20, listW - 8, 18, b.title(), () -> {
                selected = b.id;
                poolScroll = 0;
                rebuildWidgets();
            }).accent(0xFF000000 | b.color);
            btn.selected = b.id.equals(selected);
            addRenderableWidget(btn);
        }
        BannerDefinition b = banner();
        int cx = left + listW + 4;
        int midW = boxW - listW - Math.max(150, boxW / 3) - 8;
        int by = top + boxH - 26;
        if (b != null) {
            int c1 = GachaService.singleCost(b), c10 = GachaService.tenCost(b);
            AGButton one = new AGButton(cx + 4, by, midW / 2 - 6, 20, Lang.tr("gui.pull_one", c1), () -> send(ActionPacket.of(ActionPacket.Action.PULL, b.id.toString(), "", 1)));
            one.active = d.crystals >= c1;
            AGButton ten = new AGButton(cx + midW / 2 + 2, by, midW / 2 - 6, 20, Lang.tr("gui.pull_ten", c10), () -> send(ActionPacket.of(ActionPacket.Action.PULL, b.id.toString(), "", 10))).accent(Theme.GOLD);
            ten.active = d.crystals >= c10;
            addRenderableWidget(one);
            addRenderableWidget(ten);
        }
        int rx = left + boxW - Math.max(150, boxW / 3);
        int rw = Math.max(150, boxW / 3) - 4;
        // target system
        CharacterDefinition target = AGData.CHARACTERS.get(d.target);
        addRenderableWidget(new AGButton(rx, top + boxH - 48, rw, 18,
                target == null ? Lang.tr("gui.choose_target") : Lang.tr("gui.target", target.name()), this::cycleTarget));
        AGButton redeem = new AGButton(rx, top + boxH - 26, rw / 2 - 2, 20,
                Lang.tr("gui.redeem", target == null ? 0 : AGConfig.targetSealCost(target.rarity)), () -> send(ActionPacket.of(ActionPacket.Action.REDEEM_TARGET)));
        redeem.active = target != null && d.seals >= AGConfig.targetSealCost(target.rarity);
        addRenderableWidget(redeem.accent(Theme.GOOD));
        AGButton hist = new AGButton(rx + rw / 2 + 2, top + boxH - 26, rw / 2 - 2, 20, Lang.tr(showHistory ? "gui.rates" : "gui.history"), () -> {
            showHistory = !showHistory;
            rebuildWidgets();
        });
        addRenderableWidget(hist);
    }

    private void cycleTarget() {
        List<CharacterDefinition> all = new ArrayList<>();
        for (CharacterDefinition c : AGData.CHARACTERS.values()) if (!c.hidden && c.gacha) all.add(c);
        all.sort(Comparator.comparingInt((CharacterDefinition c) -> -c.rarity).thenComparing(c -> c.id.toString()));
        if (all.isEmpty()) return;
        int idx = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(ClientData.DATA.target)) idx = i;
        CharacterDefinition next = all.get((idx + 1) % all.size());
        send(ActionPacket.of(ActionPacket.Action.SET_TARGET, next.id.toString()));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int listW = Math.max(90, boxW / 5);
        if (mx < left + listW) {
            bannerScroll = Math.max(0, bannerScroll - (int) Math.signum(delta));
            rebuildWidgets();
            return true;
        }
        poolScroll = Math.max(0, poolScroll - (int) Math.signum(delta));
        return true;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mx, int my, float pt) {
        PlayerData d = ClientData.DATA;
        int listW = Math.max(90, boxW / 5);
        GuiUtil.panel(g, left, top, listW, boxH);
        int bannerRows = Math.max(1, (boxH - 20) / 20);
        if (banners.size() > bannerRows) {
            int below = banners.size() - bannerRows - bannerScroll;
            String hint = (bannerScroll > 0 ? "▲ " : "") + (below > 0 ? "▼ +" + below : "");
            GuiUtil.centered(g, font, Component.literal(hint), left + listW / 2, top + boxH - 11, Theme.MUTED);
        }
        BannerDefinition b = banner();
        int cx = left + listW + 4;
        int rwFull = Math.max(150, boxW / 3);
        int midW = boxW - listW - rwFull - 8;
        int col = b == null ? Theme.ACCENT : 0xFF000000 | b.color;
        GuiUtil.glowPanel(g, cx, top, midW, boxH, col);
        if (b == null) {
            GuiUtil.centered(g, font, Lang.tr("gui.no_banners"), cx + midW / 2, top + boxH / 2, Theme.MUTED);
            return;
        }
        // banner art: gradient + magic circle + featured character
        g.fillGradient(cx + 1, top + 1, cx + midW - 1, top + boxH - 30, Theme.withAlpha(col, 0x50), 0x10000000);
        GuiUtil.scaled(g, font, b.title(), cx + 8, top + 8, Theme.TEXT, Math.max(0.8F, Math.min(1.4F, (midW - 16) / (float) Math.max(1, font.width(b.title())))));
        CharacterDefinition feat = AGData.CHARACTERS.get(b.featured);
        int circleY = top + boxH - 52;
        drawCircle(g, cx + midW / 2, circleY, Math.min(midW / 3, 60), col);
        if (feat != null) {
            CompanionEntity e = GuiUtil.display(feat.id, "base", "default");
            // keep the model below the title/info block so the text never sits behind it
            int scale = Math.max(26, Math.min(62, (circleY - (top + 72)) / 2));
            GuiUtil.renderEntity(g, cx + midW / 2, circleY, scale, (float) Math.sin(ticks * 0.03) * 25F, e);
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            GuiUtil.text(g, font, Lang.tr("gui.featured"), cx + 8, top + 24, Theme.MUTED);
            GuiUtil.text(g, font, feat.name(), cx + 8, top + 35, Theme.TEXT);
            GuiUtil.stars(g, font, feat.rarity, cx + 8, top + 46);
            GuiUtil.text(g, font, feat.animeName(), cx + 8, top + 57, Theme.MUTED);
            g.pose().popPose();
        }
        // right column
        int rx = left + boxW - rwFull;
        int rw = rwFull - 4;
        GuiUtil.panel(g, rx - 2, top, rw + 4, boxH);
        int y = top + 6;
        GuiUtil.text(g, font, Lang.tr("gui.crystals", d.crystals), rx + 4, y, Theme.ACCENT);
        y += 11;
        GuiUtil.text(g, font, Lang.tr("gui.seals", d.seals), rx + 4, y, Theme.GOOD);
        y += 14;
        if (showHistory) {
            GuiUtil.text(g, font, Lang.tr("gui.history"), rx + 4, y, Theme.TEXT);
            y += 12;
            int max = (top + boxH - 54 - y) / 10;
            int i = 0;
            for (PlayerData.HistoryEntry h : d.history) {
                if (i++ >= max) break;
                CharacterDefinition c = h.character() == null ? null : AGData.CHARACTERS.get(h.character());
                Component name = h.character() == null ? Lang.tr("gui.tier_reward") : c == null ? Component.literal(h.character().getPath()) : c.name();
                g.drawString(font, "★" + h.rarity(), rx + 4, y, Theme.rarity(h.rarity()), false);
                GuiUtil.text(g, font, name.copy().append(h.isNew() ? " NEW" : ""), rx + 22, y, h.isNew() ? Theme.GOLD : Theme.TEXT);
                y += 10;
            }
            return;
        }
        GuiUtil.text(g, font, Lang.tr("gui.rates"), rx + 4, y, Theme.TEXT);
        y += 11;
        List<GachaService.RateLine> table = GachaService.rateTable(b);
        for (GachaService.RateLine line : table) {
            g.drawString(font, "★".repeat(line.rarity()), rx + 4, y, Theme.rarity(line.rarity()), false);
            String pct = String.format(java.util.Locale.ROOT, "%.1f%%", line.chance() * 100);
            Component src = switch (line.source()) {
                case BANNER -> Lang.tr("gui.rate_src_banner", line.count());
                case FILL -> Lang.tr("gui.rate_src_fill", line.count());
                case ITEMS -> Lang.tr("gui.rate_src_items");
            };
            int sx = rx + 4 + font.width("★★★★★★") + 4;
            GuiUtil.clipped(g, font, src, sx, y, rx + rw - font.width(pct) - 4 - sx, line.source() == GachaService.Source.BANNER ? Theme.MUTED : 0xFFB8A070);
            g.drawString(font, pct, rx + rw - font.width(pct), y, Theme.TEXT, false);
            y += 10;
        }
        y += 4;
        GuiUtil.text(g, font, Lang.tr("gui.pity"), rx + 4, y, Theme.TEXT);
        y += 11;
        y = pity(g, rx + 4, y, rw - 8, "4★", d.pity4, AGConfig.PITY_4.get(), Theme.rarity(4));
        y = pity(g, rx + 4, y, rw - 8, "5★", d.pity5, AGConfig.PITY_5.get(), Theme.rarity(5));
        y = pity(g, rx + 4, y, rw - 8, "6★", d.pity6, AGConfig.PITY_6.get(), Theme.rarity(6));
        y += 3;
        GuiUtil.text(g, font, Lang.tr("gui.pool"), rx + 4, y, Theme.TEXT);
        y += 11;
        // full list of possible rewards: own pool, characters filled from the standard pool, tier reward items
        List<CharacterDefinition> own = GachaService.pool(b);
        List<CharacterDefinition> pool = new ArrayList<>(own);
        BannerDefinition fill = GachaService.fillBanner(b);
        java.util.Set<Integer> fillRarities = new java.util.HashSet<>();
        java.util.Set<Integer> itemRarities = new java.util.TreeSet<>();
        for (GachaService.RateLine line : table) {
            if (line.source() == GachaService.Source.FILL) fillRarities.add(line.rarity());
            if (line.source() == GachaService.Source.ITEMS) itemRarities.add(line.rarity());
        }
        if (fill != null) for (CharacterDefinition c : GachaService.pool(fill)) if (fillRarities.contains(c.rarity) && !pool.contains(c)) pool.add(c);
        pool.sort(Comparator.comparingInt((CharacterDefinition c) -> -c.rarity).thenComparing(c -> c.id.toString()));
        List<Object> rows = new ArrayList<>(pool);
        rows.addAll(itemRarities);
        int rowsPerCol = Math.max(1, (top + boxH - 52 - y) / 10);
        int cols = rows.size() > rowsPerCol ? 2 : 1;
        int colW = (rw - 4) / cols;
        int visible = rowsPerCol * cols;
        poolScroll = Math.max(0, Math.min(poolScroll, Math.max(0, rows.size() - visible)));
        for (int i = poolScroll; i < Math.min(rows.size(), poolScroll + visible); i++) {
            Object row = rows.get(i);
            int slot = i - poolScroll;
            int px = rx + 4 + (slot / rowsPerCol) * colW;
            int py = y + (slot % rowsPerCol) * 10;
            if (row instanceof Integer r) {
                g.drawString(font, "★" + r, px, py, Theme.rarity(r), false);
                GuiUtil.clipped(g, font, Lang.tr("gui.tier_reward"), px + 16, py, colW - 20, 0xFFB8A070);
                continue;
            }
            CharacterDefinition c = (CharacterDefinition) row;
            boolean owned = d.collection.containsKey(c.id);
            boolean filled = !own.contains(c);
            g.drawString(font, "★" + c.rarity, px, py, Theme.rarity(c.rarity), false);
            String clipped = font.plainSubstrByWidth((filled ? "◦" : "") + c.name().getString(), colW - 20);
            g.drawString(font, clipped, px + 16, py, owned ? Theme.TEXT : Theme.MUTED, false);
        }
        int hidden = rows.size() - Math.min(rows.size(), poolScroll + visible);
        if (hidden > 0 || poolScroll > 0) {
            String more = (poolScroll > 0 ? "▲ " : "") + (hidden > 0 ? "+" + hidden + " ▼" : "");
            g.drawString(font, more, rx + rw - font.width(more), y - 11, Theme.MUTED, false);
        }
    }

    private int pity(GuiGraphics g, int x, int y, int w, String label, int value, int max, int color) {
        g.drawString(font, label, x, y, color, false);
        String s = value + "/" + max;
        GuiUtil.bar(g, x + 18, y + 2, w - 22 - font.width(s), 4, value / (double) max, color);
        g.drawString(font, s, x + w - font.width(s), y, Theme.MUTED, false);
        return y + 10;
    }

    private void drawCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        int segments = 48;
        float rot = ticks * 0.02F;
        for (int i = 0; i < segments; i++) {
            double a = rot + i * Math.PI * 2 / segments;
            int x = cx + (int) (Math.cos(a) * r);
            int y = cy + (int) (Math.sin(a) * r * 0.28);
            g.fill(x, y, x + 2, y + 1, Theme.withAlpha(color, 0xC0));
            double a2 = -rot * 1.5 + i * Math.PI * 2 / segments;
            int x2 = cx + (int) (Math.cos(a2) * r * 0.7);
            int y2 = cy + (int) (Math.sin(a2) * r * 0.7 * 0.28);
            if (i % 2 == 0) g.fill(x2, y2, x2 + 1, y2 + 1, Theme.withAlpha(color, 0x90));
        }
    }
}

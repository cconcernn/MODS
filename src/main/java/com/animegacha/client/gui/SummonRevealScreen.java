package com.animegacha.client.gui;

import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.data.AGData;
import com.animegacha.gacha.GachaService;
import com.animegacha.util.Lang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Purely visual summon animation. Results were already decided and granted by the server before this screen opens.
 * Stages per card: darken -> particles gather -> magic circle -> orb -> rarity flash -> silhouette -> reveal -> info.
 * Ten-pulls show each card in turn, then a summary grid. Any key / click skips the current stage; Esc or "Skip" jumps to the summary.
 */
public class SummonRevealScreen extends Screen {
    private static final int T_DARK = 10, T_GATHER = 30, T_CIRCLE = 50, T_ORB = 66, T_FLASH = 74, T_SIL = 90, T_REVEAL = 104;
    private final Screen previous;
    private final List<GachaService.PullResult> results;
    private int index;
    private int t;
    private boolean summary;
    private final List<float[]> particles = new ArrayList<>();
    private final Random random = new Random();
    private AGButton skipButton, nextButton;

    public SummonRevealScreen(Screen previous, List<GachaService.PullResult> results, boolean skip) {
        super(Lang.tr("gui.summoning"));
        this.previous = previous;
        this.results = results;
        this.summary = skip || results.isEmpty();
        if (summary && results.size() == 1) {
            this.summary = false;
            this.t = T_REVEAL;
        }
    }

    private GachaService.PullResult current() {
        return results.get(Math.min(index, results.size() - 1));
    }

    @Override
    protected void init() {
        skipButton = addRenderableWidget(new AGButton(width - 64, 6, 58, 16, Lang.tr("gui.skip"), this::skipAll));
        nextButton = addRenderableWidget(new AGButton(width / 2 - 50, height - 28, 100, 20, Lang.tr("gui.next"), this::advance).accent(Theme.GOLD));
        updateButtons();
    }

    private void updateButtons() {
        if (skipButton == null) return;
        skipButton.visible = !summary && results.size() > 1;
        nextButton.visible = summary || t >= T_REVEAL;
        nextButton.setMessage(summary || (results.size() == 1) ? Lang.tr("gui.confirm") : index + 1 >= results.size() ? Lang.tr("gui.summary") : Lang.tr("gui.next"));
    }

    private void skipAll() {
        if (results.size() > 1) summary = true;
        else t = T_REVEAL;
        updateButtons();
    }

    private void advance() {
        if (summary) {
            onClose();
            return;
        }
        if (t < T_REVEAL) {
            t = T_REVEAL;
        } else if (index + 1 < results.size()) {
            index++;
            t = T_DARK;
            particles.clear();
        } else if (results.size() > 1) {
            summary = true;
        } else {
            onClose();
            return;
        }
        updateButtons();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (!summary && t < T_REVEAL) {
            t = T_REVEAL;
            updateButtons();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { // escape: never lose the summary, go to it first
            if (!summary && results.size() > 1) {
                skipAll();
                return true;
            }
            onClose();
            return true;
        }
        if (key == 32 || key == 257) {
            advance();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(previous instanceof AGScreen ? AGScreen.create(0) : previous);
    }

    @Override
    public void tick() {
        GuiUtil.tickDisplays();
        if (summary) return;
        int before = t;
        t++;
        GachaService.PullResult r = current();
        if (t < T_ORB) {
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                double dist = 80 + random.nextDouble() * 80;
                particles.add(new float[]{(float) (Math.cos(a) * dist), (float) (Math.sin(a) * dist), 0, random.nextFloat()});
            }
        }
        for (float[] p : particles) {
            p[0] *= 0.9F;
            p[1] *= 0.9F;
            p[2]++;
        }
        particles.removeIf(p -> p[2] > 30);
        if (minecraft != null && minecraft.getSoundManager() != null) {
            if (before < T_CIRCLE && t >= T_CIRCLE) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F));
            if (before < T_FLASH && t >= T_FLASH) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(r.rarity() >= 5 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F + r.rarity() * 0.1F));
        }
        updateButtons();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float tt = t + (summary ? 0 : pt);
        float dark = Math.min(1F, tt / T_DARK);
        g.fill(0, 0, width, height, ((int) (0xF0 * (summary ? 1 : dark)) << 24) | 0x07060A);
        if (summary) {
            renderSummary(g, mx, my);
        } else {
            renderCard(g, tt);
        }
        super.render(g, mx, my, pt);
    }

    private void renderCard(GuiGraphics g, float tt) {
        GachaService.PullResult r = current();
        CharacterDefinition c = AGData.CHARACTERS.get(r.character());
        int rc = Theme.rarity(r.rarity());
        int cx = width / 2, cy = height / 2;
        // vertical layout derived from the screen height so the info block never covers the circle or the Next button
        int circleR = (int) (Math.min(width, height) * 0.26F);
        int infoTop = height - 34 - (r.featured() ? 66 : 54);
        int feetY = Math.min(cy + 40, infoTop - (int) (circleR * 0.3F) - 4);
        // stage colour: neutral violet until the rarity flash, so the result is not spoiled too early
        int col = tt < T_ORB ? Theme.ACCENT : rc;
        if (results.size() > 1) GuiUtil.centered(g, font, Component.literal((index + 1) + " / " + results.size()), cx, 8, Theme.MUTED);
        // particles gathering
        for (float[] p : particles) {
            int a = (int) (255 * (1 - p[2] / 30F));
            g.fill(cx + (int) p[0], cy + (int) p[1], cx + (int) p[0] + 2, cy + (int) p[1] + 2, Theme.withAlpha(col, Mth.clamp(a, 0, 255)));
        }
        // magic circle
        if (tt >= T_GATHER) {
            float grow = Math.min(1F, (tt - T_GATHER) / (T_CIRCLE - T_GATHER));
            int r1 = (int) (circleR * grow);
            circle(g, cx, feetY, r1, 0.3F, tt * 0.03F, col, 96);
            circle(g, cx, feetY, (int) (r1 * 0.72F), 0.3F, -tt * 0.05F, col, 64);
            if (tt >= T_CIRCLE) circle(g, cx, feetY, (int) (r1 * 0.45F), 0.3F, tt * 0.08F, rcOr(col, tt), 40);
        }
        // orb
        if (tt >= T_CIRCLE && tt < T_SIL + 6) {
            float grow = Math.min(1F, (tt - T_CIRCLE) / (T_ORB - T_CIRCLE));
            float pulse = 1F + 0.1F * Mth.sin(tt * 0.6F);
            int rad = (int) (6 + 18 * grow * pulse);
            for (int i = rad; i > 0; i -= 2) {
                int a = (int) (40 + 200 * (1 - i / (float) rad));
                g.fill(cx - i, feetY - 40 - i, cx + i, feetY - 40 + i, Theme.withAlpha(col, Math.min(255, a / 3)));
            }
        }
        // rarity flash
        if (tt >= T_FLASH && tt < T_FLASH + 10) {
            int a = (int) (200 * (1 - (tt - T_FLASH) / 10F));
            g.fill(0, 0, width, height, Theme.withAlpha(r.rarity() >= 5 ? rc : 0xFFFFFFFF, Mth.clamp(a, 0, 255)));
        }
        // silhouette -> reveal
        if (tt >= T_FLASH && c != null) {
            int scale = Math.max(24, Math.min(110, Math.min(height / 4, (int) ((feetY - 22) / 2.1F))));
            if (tt < T_REVEAL) {
                // silhouette: draw the model then a dark overlay over it
                GuiUtil.renderEntity(g, cx, feetY, scale, (tt - T_FLASH) * 6F, GuiUtil.display(c.id, "base", "default"));
                int a = (int) (240 * (1 - Math.max(0, tt - T_SIL) / (T_REVEAL - T_SIL)));
                g.pose().pushPose();
                g.pose().translate(0, 0, 300);
                g.fill(cx - scale, feetY - scale * 2 - 10, cx + scale, feetY + 2, Theme.withAlpha(0xFF050408, Mth.clamp(a, 0, 255)));
                g.pose().popPose();
            } else {
                GuiUtil.renderEntity(g, cx, feetY, scale, Mth.sin(tt * 0.05F) * 20F, GuiUtil.display(c.id, "base", "default"));
            }
        }
        // info
        if (tt >= T_REVEAL) {
            float a = Math.min(1F, (tt - T_REVEAL) / 10F);
            int alpha = (int) (255 * a);
            int iy = infoTop;
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            Component name = c == null ? Component.literal(r.character().toString()) : c.name();
            GuiUtil.scaled(g, font, name, cx - (int) (font.width(name) * 1.6F / 2), iy, Theme.withAlpha(rc, Math.max(alpha, 8)), 1.6F);
            iy += 18;
            String stars = "★".repeat(r.rarity());
            g.drawString(font, stars, cx - font.width(stars) / 2, iy, Theme.withAlpha(rc, Math.max(alpha, 8)), true);
            iy += 12;
            if (c != null) {
                Component sub = c.animeName().copy().append(" · ").append(c.className());
                g.drawString(font, sub, cx - font.width(sub) / 2, iy, Theme.withAlpha(Theme.MUTED, Math.max(alpha, 8)), false);
                iy += 12;
            }
            Component status = r.isNew() ? Lang.tr("gui.new_character") : Lang.tr("gui.duplicate_shards", r.shards());
            g.drawString(font, status, cx - font.width(status) / 2, iy, Theme.withAlpha(r.isNew() ? Theme.GOLD : Theme.GOOD, Math.max(alpha, 8)), true);
            if (r.featured()) {
                iy += 12;
                Component f = Lang.tr("gui.featured");
                g.drawString(font, f, cx - font.width(f) / 2, iy, Theme.withAlpha(Theme.ACCENT, Math.max(alpha, 8)), false);
            }
            g.pose().popPose();
        }
    }

    private int rcOr(int col, float tt) {
        return tt >= T_FLASH ? col : Theme.ACCENT_SOFT;
    }

    private void circle(GuiGraphics g, int cx, int cy, int r, float squash, float rot, int col, int seg) {
        for (int i = 0; i < seg; i++) {
            double a = rot + i * Math.PI * 2 / seg;
            int x = cx + (int) (Math.cos(a) * r);
            int y = cy + (int) (Math.sin(a) * r * squash);
            g.fill(x, y, x + 2, y + 1, Theme.withAlpha(col, 0xD0));
        }
        // runes: spokes every 1/6 turn
        for (int i = 0; i < 6; i++) {
            double a = rot * 2 + i * Math.PI / 3;
            int x = cx + (int) (Math.cos(a) * r * 0.85);
            int y = cy + (int) (Math.sin(a) * r * 0.85 * squash);
            g.fill(x - 1, y - 1, x + 2, y + 1, Theme.withAlpha(col, 0xFF));
        }
    }

    private void renderSummary(GuiGraphics g, int mx, int my) {
        GuiUtil.centered(g, font, Lang.tr("gui.summary"), width / 2, 10, Theme.TEXT);
        int n = results.size();
        int cols = n > 5 ? 5 : n;
        int rows = (n + cols - 1) / cols;
        int cw = Math.min(70, (width - 20) / cols - 6);
        int ch = Math.min(100, (height - 70) / rows - 6);
        int gx = width / 2 - (cols * (cw + 6) - 6) / 2;
        int gy = 26;
        for (int i = 0; i < n; i++) {
            GachaService.PullResult r = results.get(i);
            CharacterDefinition c = AGData.CHARACTERS.get(r.character());
            int x = gx + (i % cols) * (cw + 6), y = gy + (i / cols) * (ch + 6);
            int rc = Theme.rarity(r.rarity());
            g.fill(x, y, x + cw, y + ch, Theme.PANEL);
            g.fillGradient(x + 1, y + 1, x + cw - 1, y + ch - 1, Theme.withAlpha(rc, 0x50), 0x00000000);
            g.renderOutline(x, y, cw, ch, rc);
            if (c != null) GuiUtil.renderEntity(g, x + cw / 2, y + ch - 24, Math.max(16, ch / 4), 15F, GuiUtil.display(c.id, "base", "default"));
            g.fill(x + 1, y + ch - 22, x + cw - 1, y + ch - 1, 0xC0000000);
            String name = font.plainSubstrByWidth(c == null ? r.character().getPath() : c.name().getString(), cw - 4);
            g.drawString(font, name, x + 2, y + ch - 20, Theme.TEXT, false);
            g.drawString(font, "★" + r.rarity(), x + 2, y + ch - 10, rc, false);
            String tag = r.isNew() ? "NEW" : "+" + r.shards();
            g.drawString(font, tag, x + cw - 2 - font.width(tag), y + ch - 10, r.isNew() ? Theme.GOLD : Theme.GOOD, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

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
 * <p>
 * Each rarity has its own presentation: 2-star is short and plain, 3-star adds a soft flash, 4-star a pulsing orb,
 * 5-star golden light rays and a screen shake, 6-star a slower build-up, a double flash, expanding shockwaves and a
 * starburst. Pulls that gave tier reward items show the items instead of a character.
 */
public class SummonRevealScreen extends Screen {
    private static final int T_DARK = 10, T_GATHER = 30, T_CIRCLE = 50, T_ORB = 66, T_FLASH = 74, T_SIL = 90, T_REVEAL = 104;
    private final Screen previous;
    private final List<GachaService.PullResult> results;
    private int index;
    private float t;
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

    /** Animation speed per rarity: common results resolve quickly, mythic ones take their time. */
    private static float speed(int rarity) {
        return switch (rarity) {
            case 2 -> 1.9F;
            case 3 -> 1.5F;
            case 4 -> 1.2F;
            case 5 -> 1.0F;
            default -> 0.8F;
        };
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

    private int ticksOpen;

    @Override
    public void tick() {
        ticksOpen++;
        GuiUtil.tickDisplays();
        if (summary) return;
        float before = t;
        GachaService.PullResult r = current();
        t += speed(r.rarity());
        if (t < T_ORB) {
            for (int i = 0; i < (r.rarity() >= 5 ? 5 : r.rarity() >= 4 ? 3 : 2); i++) {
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
            if (before < T_FLASH && t >= T_FLASH) {
                var sound = switch (r.rarity()) {
                    case 6 -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
                    case 5 -> SoundEvents.PLAYER_LEVELUP;
                    case 4 -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                    default -> SoundEvents.EXPERIENCE_ORB_PICKUP;
                };
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 0.7F + r.rarity() * 0.1F));
            }
            if (r.rarity() >= 6 && before < T_ORB && t >= T_ORB) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_ACTIVATE, 0.6F));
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
        CharacterDefinition c = r.character() == null ? null : AGData.CHARACTERS.get(r.character());
        int rarity = r.rarity();
        int rc = Theme.rarity(rarity);
        int cx = width / 2, cy = height / 2;
        // 5-6 star: screen shake around the flash
        g.pose().pushPose();
        if (rarity >= 5 && tt >= T_FLASH - 4 && tt < T_FLASH + 14) {
            float amp = (rarity >= 6 ? 5F : 2.5F) * (1F - Math.abs(tt - T_FLASH) / 14F);
            g.pose().translate(Mth.sin(tt * 3.1F) * amp, Mth.cos(tt * 2.3F) * amp, 0);
        }
        // vertical layout derived from the screen height so the info block never covers the circle or the Next button
        int circleR = (int) (Math.min(width, height) * 0.26F);
        int infoTop = height - 34 - (r.featured() || r.fromFill() ? 66 : 54);
        int feetY = Math.min(cy + 40, infoTop - (int) (circleR * 0.3F) - 4);
        // stage colour: neutral violet until the orb forms, so the result is not spoiled too early
        int col = tt < T_ORB ? Theme.ACCENT : rc;
        // 5-6 star: golden / crimson light rays from the orb
        if (rarity >= 5 && tt >= T_ORB) {
            int rays = rarity >= 6 ? 16 : 10;
            float len = Math.min(1F, (tt - T_ORB) / 20F) * Math.max(width, height) * 0.6F;
            for (int i = 0; i < rays; i++) {
                double a = tt * 0.01 * (rarity >= 6 ? -1 : 1) + i * Math.PI * 2 / rays;
                for (int k = 8; k < (int) len; k += 3) {
                    int x = cx + (int) (Math.cos(a) * k), y = feetY - 40 + (int) (Math.sin(a) * k);
                    int alpha = (int) (110 * (1 - k / Math.max(1F, len)));
                    g.fill(x, y, x + 2, y + 2, Theme.withAlpha(rc, Mth.clamp(alpha, 0, 255)));
                }
            }
        }
        // 6 star: expanding shockwave rings after the flash
        if (rarity >= 6 && tt >= T_FLASH) {
            for (int w = 0; w < 3; w++) {
                float age = tt - T_FLASH - w * 7;
                if (age < 0 || age > 30) continue;
                circle(g, cx, feetY - 40, (int) (age * 9), 1F, age * 0.05F, Theme.withAlpha(rc, (int) (220 * (1 - age / 30F))), 72);
            }
        }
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
        // rarity flash: none for 2-star, soft white for 3-4, coloured for 5, double for 6
        if (rarity >= 3 && tt >= T_FLASH && tt < T_FLASH + 10) {
            int peak = rarity == 3 ? 90 : rarity == 4 ? 150 : 210;
            int a = (int) (peak * (1 - (tt - T_FLASH) / 10F));
            g.fill(0, 0, width, height, Theme.withAlpha(rarity >= 5 ? rc : 0xFFFFFFFF, Mth.clamp(a, 0, 255)));
        }
        if (rarity >= 6 && tt >= T_FLASH + 12 && tt < T_FLASH + 20) {
            int a = (int) (160 * (1 - (tt - T_FLASH - 12) / 8F));
            g.fill(0, 0, width, height, Theme.withAlpha(0xFFFFFFFF, Mth.clamp(a, 0, 255)));
        }
        // tier reward items instead of a character
        if (tt >= T_FLASH && r.isItems()) {
            int n = Math.max(1, r.items().size());
            for (int i = 0; i < r.items().size(); i++) {
                int ix = cx - n * 14 + i * 28 + 6;
                g.pose().pushPose();
                g.pose().translate(ix, feetY - 60, 0);
                g.pose().scale(1.6F, 1.6F, 1F);
                g.renderItem(r.items().get(i), 0, 0);
                g.renderItemDecorations(font, r.items().get(i), 0, 0);
                g.pose().popPose();
            }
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
            Component name = r.isItems() ? Lang.tr("gui.tier_reward") : c == null ? Component.literal(r.character().toString()) : c.name();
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
            Component status = r.isItems() ? Lang.tr("gui.tier_reward_desc") : r.isNew() ? Lang.tr("gui.new_character") : Lang.tr("gui.duplicate_shards", r.shards());
            g.drawString(font, status, cx - font.width(status) / 2, iy, Theme.withAlpha(r.isNew() ? Theme.GOLD : Theme.GOOD, Math.max(alpha, 8)), true);
            if (r.fromFill()) {
                iy += 12;
                Component f = Lang.tr("gui.from_standard_pool");
                g.drawString(font, f, cx - font.width(f) / 2, iy, Theme.withAlpha(Theme.MUTED, Math.max(alpha, 8)), false);
            }
            if (r.featured()) {
                iy += 12;
                Component f = Lang.tr("gui.featured");
                g.drawString(font, f, cx - font.width(f) / 2, iy, Theme.withAlpha(Theme.ACCENT, Math.max(alpha, 8)), false);
            }
            g.pose().popPose();
        }
        g.pose().popPose();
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
            CharacterDefinition c = r.character() == null ? null : AGData.CHARACTERS.get(r.character());
            int x = gx + (i % cols) * (cw + 6), y = gy + (i / cols) * (ch + 6);
            int rc = Theme.rarity(r.rarity());
            g.fill(x, y, x + cw, y + ch, Theme.PANEL);
            g.fillGradient(x + 1, y + 1, x + cw - 1, y + ch - 1, Theme.withAlpha(rc, 0x50), 0x00000000);
            g.renderOutline(x, y, cw, ch, rc);
            if (r.rarity() >= 5) g.renderOutline(x - 1, y - 1, cw + 2, ch + 2, Theme.withAlpha(rc, 0x80 + (int) (0x7F * Math.abs(Mth.sin((ticksOpen) * 0.1F)))));
            if (c != null) GuiUtil.renderEntity(g, x + cw / 2, y + ch - 24, Math.max(16, ch / 4), 15F, GuiUtil.display(c.id, "base", "default"));
            if (r.isItems()) for (int k = 0; k < r.items().size(); k++) {
                g.renderItem(r.items().get(k), x + cw / 2 - r.items().size() * 9 + k * 18 + 1, y + ch / 2 - 16);
                g.renderItemDecorations(font, r.items().get(k), x + cw / 2 - r.items().size() * 9 + k * 18 + 1, y + ch / 2 - 16);
            }
            g.fill(x + 1, y + ch - 22, x + cw - 1, y + ch - 1, 0xC0000000);
            String name = font.plainSubstrByWidth(r.isItems() ? Lang.tr("gui.tier_reward").getString() : c == null ? r.character().getPath() : c.name().getString(), cw - 4);
            g.drawString(font, name, x + 2, y + ch - 20, Theme.TEXT, false);
            g.drawString(font, "★" + r.rarity(), x + 2, y + ch - 10, rc, false);
            String tag = r.isItems() ? "" : r.isNew() ? "NEW" : "+" + r.shards();
            g.drawString(font, tag, x + cw - 2 - font.width(tag), y + ch - 10, r.isNew() ? Theme.GOLD : Theme.GOOD, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

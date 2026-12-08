package com.animegacha.client.hud;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.capability.PlayerData;
import com.animegacha.client.ClientData;
import com.animegacha.client.KeyBindings;
import com.animegacha.client.gui.Theme;
import com.animegacha.config.AGClientConfig;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Ability bar: slots with cooldown sweep, cost, key hints and optional mana / stamina bars. Fully client-configurable. */
public class AbilityHud implements IGuiOverlay {
    private static final int SLOT = 20, GAP = 2;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenW, int screenH) {
        Minecraft mc = Minecraft.getInstance();
        if (!AGClientConfig.HUD_ENABLED.get() || mc.player == null || mc.options.hideGui || mc.level == null) return;
        if (!ClientData.received) return;
        PlayerData d = ClientData.DATA;
        int slots = d.unlockedSlots(AGConfig.BASE_ABILITY_SLOTS.get(), AGConfig.MAX_ABILITY_SLOTS.get());
        boolean any = false;
        for (int i = 0; i < slots; i++) if (d.abilitySlots[i] != null) any = true;
        boolean bars = AGClientConfig.SHOW_RESOURCE_BARS.get();
        if (!any && !bars) return;
        float scale = AGClientConfig.HUD_SCALE.get().floatValue();
        int alpha = (int) (AGClientConfig.HUD_OPACITY.get() * 255) & 0xFF;
        int w = slots * (SLOT + GAP) - GAP;
        int h = SLOT + (bars ? 10 : 0);
        int ox = AGClientConfig.HUD_OFFSET_X.get(), oy = AGClientConfig.HUD_OFFSET_Y.get();
        float sw = screenW / scale, sh = screenH / scale;
        float x, y;
        switch (AGClientConfig.HUD_ANCHOR.get()) {
            case TOP_LEFT -> { x = ox; y = oy; }
            case TOP_RIGHT -> { x = sw - w - ox; y = oy; }
            case BOTTOM_RIGHT -> { x = sw - w - ox; y = sh - h - oy; }
            case BOTTOM_CENTER -> { x = (sw - w) / 2F + ox; y = sh - h - oy - 50; }
            default -> { x = ox; y = sh - h - oy; }
        }
        Font font = mc.font;
        long now = mc.level.getGameTime();
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1F);
        g.pose().translate(x, y, 0);
        if (bars) {
            bar(g, 0, 0, w, 3, ClientData.mana / ClientData.maxMana, Theme.MANA, alpha);
            bar(g, 0, 5, w, 3, ClientData.stamina / ClientData.maxStamina, Theme.STAMINA, alpha);
            g.pose().translate(0, 10, 0);
        }
        for (int i = 0; i < slots; i++) {
            int sx = i * (SLOT + GAP);
            g.fill(sx, 0, sx + SLOT, SLOT, Theme.withAlpha(0xFF15121C, alpha));
            ResourceLocation id = d.abilitySlots[i];
            AbilityDefinition a = id == null ? null : AGData.ABILITIES.get(id);
            int border = Theme.withAlpha(Theme.BORDER, alpha);
            if (a != null) {
                int col = 0xFF000000 | a.iconColor;
                g.fill(sx + 2, 2, sx + SLOT - 2, SLOT - 2, Theme.withAlpha(col, alpha * 3 / 5));
                String glyph = a.icon.isEmpty() ? a.name().getString().substring(0, Math.min(2, a.name().getString().length())) : a.icon.substring(0, Math.min(2, a.icon.length()));
                g.drawString(font, glyph, sx + SLOT / 2 - font.width(glyph) / 2, 6, Theme.withAlpha(0xFFFFFFFF, alpha), true);
                Long until = d.cooldowns.get(id);
                boolean ready = true;
                if (until != null && until > now && a.cooldown > 0) {
                    ready = false;
                    float frac = Math.min(1F, (until - now) / (float) Math.max(1, a.cooldown));
                    int hgt = (int) (SLOT * frac);
                    g.fill(sx, SLOT - hgt, sx + SLOT, SLOT, Theme.withAlpha(0xFF000000, alpha * 3 / 4));
                    String s = String.valueOf((until - now + 19) / 20);
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 10);
                    g.drawString(font, s, sx + SLOT / 2 - font.width(s) / 2, 6, Theme.withAlpha(Theme.GOLD, alpha), true);
                    g.pose().popPose();
                }
                boolean affordable = ClientData.mana >= a.manaCost && ClientData.stamina >= a.staminaCost;
                if (!affordable) g.fill(sx, 0, sx + SLOT, SLOT, Theme.withAlpha(0xFF3050A0, alpha / 3));
                border = ready && affordable ? Theme.withAlpha(a.ultimate ? Theme.GOLD : col, alpha) : border;
            }
            g.renderOutline(sx, 0, SLOT, SLOT, border);
            if (i < KeyBindings.ABILITIES.length && KeyBindings.ABILITIES[i] != null) {
                String key = KeyBindings.ABILITIES[i].getTranslatedKeyMessage().getString();
                if (key.length() > 4) key = key.substring(key.length() - 1);
                g.pose().pushPose();
                g.pose().translate(sx + 1, SLOT - 6, 20);
                g.pose().scale(0.5F, 0.5F, 1F);
                g.drawString(font, key, 0, 0, Theme.withAlpha(Theme.MUTED, alpha), false);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color, int alpha) {
        frac = Math.max(0F, Math.min(1F, frac));
        g.fill(x, y, x + w, y + h, Theme.withAlpha(0xFF000000, alpha / 2));
        g.fill(x, y, x + (int) (w * frac), y + h, Theme.withAlpha(color, alpha));
    }
}

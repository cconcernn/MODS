package com.animegacha.client.gui;

import com.animegacha.character.CompanionEntity;
import com.animegacha.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GuiUtil {
    private static final Map<String, CompanionEntity> DISPLAY = new HashMap<>();

    private GuiUtil() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, Theme.PANEL);
        g.renderOutline(x, y, w, h, Theme.BORDER);
    }

    public static void glowPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, Theme.withAlpha(color, 0x40));
        g.fill(x, y, x + w, y + h, Theme.PANEL);
        g.renderOutline(x, y, w, h, Theme.withAlpha(color, 0xC0));
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, double frac, int color) {
        frac = Math.max(0, Math.min(1, frac));
        g.fill(x, y, x + w, y + h, 0xFF2A2633);
        int fw = (int) Math.round(w * frac);
        if (fw > 0) g.fillGradient(x, y, x + fw, y + h, color, Theme.withAlpha(darken(color), 0xFF));
    }

    public static int darken(int c) {
        int r = ((c >> 16) & 255) * 3 / 4, gr = ((c >> 8) & 255) * 3 / 4, b = (c & 255) * 3 / 4;
        return (r << 16) | (gr << 8) | b;
    }

    public static void text(GuiGraphics g, Font f, Component c, int x, int y, int color) {
        g.drawString(f, c, x, y, color, false);
    }

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, s, x, y, color, false);
    }

    /** Draws text cut to maxWidth (with an ellipsis) so it never runs into neighbouring widgets. Returns the drawn width. */
    public static int clipped(GuiGraphics g, Font f, Component c, int x, int y, int maxWidth, int color) {
        if (maxWidth <= 0) return 0;
        String s = c.getString();
        if (f.width(c) <= maxWidth) {
            g.drawString(f, c, x, y, color, false);
            return f.width(c);
        }
        String cut = f.plainSubstrByWidth(s, Math.max(0, maxWidth - f.width("…"))) + "…";
        g.drawString(f, cut, x, y, color, false);
        return f.width(cut);
    }

    public static void scaled(GuiGraphics g, Font f, Component c, int x, int y, int color, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(f, c, 0, 0, color, true);
        g.pose().popPose();
    }

    public static void centered(GuiGraphics g, Font f, Component c, int cx, int y, int color) {
        g.drawString(f, c, cx - f.width(c) / 2, y, color, false);
    }

    public static void stars(GuiGraphics g, Font f, int rarity, int x, int y) {
        g.drawString(f, "★".repeat(Math.max(0, rarity)), x, y, Theme.rarity(rarity), false);
    }

    public static int wrapped(GuiGraphics g, Font f, Component c, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = f.split(c, width);
        for (FormattedCharSequence l : lines) {
            g.drawString(f, l, x, y, color, false);
            y += 10;
        }
        return y;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Lazily created, never-added-to-world display entity per character (for portraits and 3D previews). */
    public static CompanionEntity display(ResourceLocation character, String form, String costume) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || character == null) return null;
        String key = character + "|" + form + "|" + costume;
        CompanionEntity e = DISPLAY.get(key);
        if (e == null || e.level() != mc.level) {
            e = ModEntities.COMPANION.get().create(mc.level);
            if (e == null) return null;
            e.setCharacter(character);
            e.setFormData(form == null ? "base" : form);
            e.setCostume(costume == null ? "default" : costume);
            e.setFlag(CompanionEntity.FLAG_DISPLAY, true);
            DISPLAY.put(key, e);
        }
        return e;
    }

    public static void tickDisplays() {
        for (CompanionEntity e : DISPLAY.values()) e.tickCount++;
    }

    public static void clearDisplays() {
        DISPLAY.clear();
    }

    /** Renders a living entity at (x, y = feet) rotated by yaw degrees. */
    public static void renderEntity(GuiGraphics g, int x, int y, int scale, float yaw, LivingEntity e) {
        if (e == null) return;
        float bodyRot = e.yBodyRot, bodyRotO = e.yBodyRotO, yRot = e.getYRot(), xRot = e.getXRot(), headO = e.yHeadRotO, head = e.yHeadRot;
        float r = 180F + yaw;
        e.yBodyRot = r;
        e.yBodyRotO = r;
        e.setYRot(r);
        e.setXRot(0);
        e.yHeadRot = r;
        e.yHeadRotO = r;
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX((float) Math.toRadians(-8));
        pose.mul(camera);
        try {
            InventoryScreen.renderEntityInInventory(g, x, y, scale, pose, camera, e);
        } catch (Exception ignored) {
            // a broken model must never crash the menu
        }
        e.yBodyRot = bodyRot;
        e.yBodyRotO = bodyRotO;
        e.setYRot(yRot);
        e.setXRot(xRot);
        e.yHeadRotO = headO;
        e.yHeadRot = head;
    }
}

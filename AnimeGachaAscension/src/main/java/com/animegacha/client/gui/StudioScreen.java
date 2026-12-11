package com.animegacha.client.gui;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.client.renderer.CompanionModel;
import com.animegacha.data.AGData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Developer "model studio" (client command /agstudio): renders a character model on a plain background as a
 * turnaround (front / right / back / left / three-quarter), an expression sheet (face close-ups) or a single big view.
 * Used to produce the reference renders of the 1.2.0 model overhaul; it never touches the world or the server.
 * Keys: 1 turnaround, 2 expressions, 3 hero view, W toggle drawn weapon, A/D rotate the hero view,
 * C cycle costume, F cycle form, N / P next / previous character.
 */
public class StudioScreen extends Screen {
    private static final String[] EXPRESSIONS = CompanionModel.EXPRESSIONS;
    private final List<ResourceLocation> ids = new ArrayList<>();
    private int index;
    private int mode = 1;
    private float heroYaw = -30;
    private boolean weapon;
    private int costume, form;
    private int motion;          // 0 standing, 1 walking, 2 running
    private int trigger = -1;
    private static final String[] TRIGGERS = com.animegacha.character.animation.CompanionAnimations.TRIGGERS;

    public StudioScreen(ResourceLocation start) {
        super(Component.literal("Studio"));
        AGData.CHARACTERS.values().stream().map(d -> d.id).sorted().forEach(ids::add);
        index = Math.max(0, ids.indexOf(start));
    }

    private CharacterDefinition def() {
        return ids.isEmpty() ? null : AGData.CHARACTERS.get(ids.get(index));
    }

    private CompanionEntity entity() {
        CharacterDefinition d = def();
        if (d == null) return null;
        String c = d.costumes.isEmpty() ? "default" : d.costumes.get(costume % d.costumes.size()).id();
        String f = d.forms.isEmpty() ? "base" : d.forms.get(form % d.forms.size()).id();
        return GuiUtil.display(d.id, f, c);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        CharacterDefinition d = def();
        switch (key) {
            case GLFW.GLFW_KEY_1 -> mode = 1;
            case GLFW.GLFW_KEY_2 -> mode = 2;
            case GLFW.GLFW_KEY_3 -> mode = 3;
            case GLFW.GLFW_KEY_W -> weapon = !weapon;
            case GLFW.GLFW_KEY_M -> motion = (motion + 1) % 3;
            case GLFW.GLFW_KEY_T -> {
                trigger = (trigger + 1) % TRIGGERS.length;
                CompanionEntity e = entity();
                if (e != null) e.triggerAnim(com.animegacha.character.animation.CompanionAnimations.ACTION, TRIGGERS[trigger]);
            }
            case GLFW.GLFW_KEY_R -> {
                // reload resource packs (models / textures / animations) and come back to the studio
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                StudioScreen self = this;
                mc.reloadResourcePacks().thenRun(() -> mc.execute(() -> { GuiUtil.clearDisplays(); mc.setScreen(self); }));
            }
            case GLFW.GLFW_KEY_A -> heroYaw -= 15;
            case GLFW.GLFW_KEY_D -> heroYaw += 15;
            case GLFW.GLFW_KEY_C -> costume++;
            case GLFW.GLFW_KEY_F -> form++;
            case GLFW.GLFW_KEY_N -> { index = (index + 1) % Math.max(1, ids.size()); costume = form = 0; }
            case GLFW.GLFW_KEY_P -> { index = (index - 1 + ids.size()) % Math.max(1, ids.size()); costume = form = 0; }
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }

    @Override
    public void tick() {
        GuiUtil.tickDisplays();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fillGradient(0, 0, width, height, 0xFF3A4454, 0xFF1C2028);
        CompanionEntity e = entity();
        CharacterDefinition d = def();
        if (e == null || d == null) return;
        CompanionModel.previewWeapon = weapon;
        // fake movement for the walk / run cycles (display entities are never ticked by the world)
        e.walkAnimation.setSpeed(motion == 0 ? 0F : motion == 1 ? 0.5F : 1F);
        e.setDeltaMovement(motion == 2 ? 0.3 : motion == 1 ? 0.1 : 0, 0, 0);
        try {
            switch (mode) {
                case 1 -> turnaround(g, e);
                case 2 -> expressions(g, e);
                default -> hero(g, e);
            }
        } finally {
            CompanionModel.previewExpression = null;
            CompanionModel.previewWeapon = null;
        }
        g.drawString(font, d.name().getString() + "  [" + e.getCostume() + " / " + e.getForm() + "]"
                + (motion > 0 ? (motion == 1 ? "  walk" : "  run") : "") + (trigger >= 0 ? "  " + TRIGGERS[trigger] : ""), 6, 6, 0xFFFFFF);
        g.drawString(font, "1 turn  2 faces  3 hero  R reload  M move  T action  W weapon  A/D rotate  C costume  F form  N/P char", 6, height - 12, 0x9098A8);
    }

    private static void preview(CompanionEntity e) {
        if (net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e)
                instanceof com.animegacha.client.renderer.CompanionRenderer r && r.getGeoModel() instanceof CompanionModel m) {
            // make sure the right model is the active one, then set the bones
            m.getBakedModel(m.getModelResource(e));
            m.applyPreview();
        }
    }

    private void turnaround(GuiGraphics g, CompanionEntity e) {
        float[] yaws = {0, 90, 180, 270};
        String[] names = {"front", "right", "back", "left"};
        int cell = width / 4;
        int scale = Math.min(cell * 4 / 5, (height - 40) * 10 / 21);
        for (int i = 0; i < 4; i++) {
            int cx = cell * i + cell / 2;
            preview(e);
            GuiUtil.renderEntity(g, cx, height - 24, scale, yaws[i], e);
            g.drawCenteredString(font, names[i], cx, 20, 0xC8D0E0);
        }
    }

    private void expressions(GuiGraphics g, CompanionEntity e) {
        int n = EXPRESSIONS.length;
        int cols = 3, rows = 2;
        int cw = width / cols, ch = (height - 30) / rows;
        int scale = (int) (ch * 1.35F);
        for (int i = 0; i < n; i++) {
            int x0 = (i % cols) * cw, y0 = 18 + (i / cols) * ch;
            CompanionModel.previewExpression = EXPRESSIONS[i];
            g.enableScissor(x0 + 2, y0 + 2, x0 + cw - 2, y0 + ch - 2);
            g.fill(x0 + 2, y0 + 2, x0 + cw - 2, y0 + ch - 2, 0xFF2A3240);
            int headY = y0 + ch / 2 + 2;
            preview(e);
            GuiUtil.renderEntity(g, x0 + cw / 2, headY + (int) (1.66F * scale), scale, -15, e);
            g.disableScissor();
            g.drawString(font, EXPRESSIONS[i], x0 + 6, y0 + 6, 0xFFFFFF);
        }
    }

    private void hero(GuiGraphics g, CompanionEntity e) {
        int scale = (height - 40) * 10 / 21;
        preview(e);
        GuiUtil.renderEntity(g, width / 2, height - 20, scale, heroYaw, e);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

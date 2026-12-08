package com.animegacha.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * All keys are re-bindable in Controls. Defaults avoid vanilla bindings: menu = Y, abilities = Alt+1..Alt+4
 * (the Alt modifier keeps hotbar keys free), the rest unbound.
 */
public final class KeyBindings {
    public static final String CATEGORY = "key.categories.animegacha";
    public static final KeyMapping MENU = new KeyMapping("key.animegacha.menu", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, CATEGORY);
    public static final KeyMapping[] ABILITIES = new KeyMapping[6];
    public static final KeyMapping SUMMON_PARTY = new KeyMapping("key.animegacha.summon_party", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
    public static final KeyMapping RECALL_ALL = new KeyMapping("key.animegacha.recall_all", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
    public static final KeyMapping CYCLE_MODE = new KeyMapping("key.animegacha.cycle_mode", KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);

    static {
        int[] defaults = {GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4};
        for (int i = 0; i < ABILITIES.length; i++) {
            if (i < defaults.length) {
                ABILITIES[i] = new KeyMapping("key.animegacha.ability_" + (i + 1), KeyConflictContext.IN_GAME, KeyModifier.ALT,
                        InputConstants.Type.KEYSYM, defaults[i], CATEGORY);
            } else {
                ABILITIES[i] = new KeyMapping("key.animegacha.ability_" + (i + 1), KeyConflictContext.IN_GAME, InputConstants.UNKNOWN, CATEGORY);
            }
        }
    }

    private KeyBindings() {}
}

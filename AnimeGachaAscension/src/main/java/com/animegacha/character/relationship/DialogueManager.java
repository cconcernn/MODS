package com.animegacha.character.relationship;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.config.AGConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;

/**
 * Personality lines. Lines are translation keys {@code dialogue.<ns>.<character>.<event>.<n>} so every character pack
 * can ship its own localized, originally written lines. Line counts per event are declared in the character JSON.
 */
public final class DialogueManager {
    private DialogueManager() {}

    public static Component line(CharacterDefinition def, String event, int index) {
        return Component.translatable("dialogue." + def.id.getNamespace() + "." + def.id.getPath() + "." + event + "." + index);
    }

    public static boolean say(CompanionEntity e, ServerPlayer owner, String event) {
        CharacterDefinition def = e.definition();
        if (def == null || !AGConfig.COMPANION_CHAT.get()) return false;
        int n = def.dialogue.getOrDefault(event, 0);
        if (n <= 0) return false;
        int idx = e.getRandom().nextInt(n);
        MutableComponent msg = Component.literal("")
                .append(def.name().copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(com.animegacha.util.TextColors.readable(def.color))).withBold(true)))
                .append(Component.literal(": ").withStyle(s -> s.withColor(0xAAAAAA)))
                .append(line(def, event, idx).copy().withStyle(s -> s.withColor(0xE8E0FF)));
        owner.sendSystemMessage(com.animegacha.brain.ReplyLanguage.localize(msg, owner));
        return true;
    }

    /**
     * Free text or a translatable component spoken by the companion (chat brain replies, job reports). Sent to the owner
     * and, when {@code range > 0}, to other players within that many blocks. Not limited by {@code companionChat}:
     * these are answers the player asked for.
     */
    public static void speak(CompanionEntity e, ServerPlayer owner, Component text, int range) {
        CharacterDefinition def = e.definition();
        Component name = def != null ? def.name() : e.getName();
        int color = def != null ? com.animegacha.util.TextColors.readable(def.color) : 0xFFFFFF;
        MutableComponent msg = Component.literal("")
                .append(name.copy().withStyle(Style.EMPTY.withColor(TextColor.fromRgb(color)).withBold(true)))
                .append(Component.literal(": ").withStyle(s -> s.withColor(0xAAAAAA)))
                .append(text.copy().withStyle(s -> s.withColor(0xE8E0FF)));
        // each listener gets the text in their own reply language (see ReplyLanguage)
        owner.sendSystemMessage(com.animegacha.brain.ReplyLanguage.localize(msg, owner));
        if (range > 0 && e.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            for (ServerPlayer p : sl.players()) {
                if (p != owner && p.distanceToSqr(e) <= (double) range * range) p.sendSystemMessage(com.animegacha.brain.ReplyLanguage.localize(msg, p));
            }
        }
    }

    public static void event(CompanionEntity e, ServerPlayer owner, String event, int cooldown) {
        if (e.canSayLine(e.level().getGameTime(), cooldown)) say(e, owner, event);
    }

    /** Called every 40 ticks from the companion; mostly does nothing. */
    public static void ambient(CompanionEntity e, ServerPlayer owner) {
        if (owner.getHealth() < owner.getMaxHealth() * 0.3F && owner.distanceToSqr(e) < 24 * 24) {
            event(e, owner, "owner_low_health", 600);
            return;
        }
        if (e.getRandom().nextInt(180) != 0 || e.getTarget() != null) return;
        long time = e.level().getDayTime() % 24000L;
        event(e, owner, time > 13000 && time < 23000 ? "night" : "idle", 1200);
    }
}

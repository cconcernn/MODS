package com.animegacha.brain;

import com.animegacha.AnimeGacha;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.Set;

/**
 * Which language companions speak to a player. By default ("auto") it is the language of the player's last message to
 * a companion: write in Russian and they answer in Russian, even when the game itself runs in English. "client" keeps
 * the game language, "ru_ru" / "en_us" force one language. Text is translated on the server from the mod's own lang
 * files, so it does not depend on the client's language setting.
 */
@Mod.EventBusSubscriber(modid = AnimeGacha.MODID)
public final class ReplyLanguage {
    public static final Set<String> SUPPORTED = Set.of("ru_ru", "en_us");
    private static final String TAG = "animegacha_reply_lang";

    private ReplyLanguage() {}

    /** Language code to translate into for this player, or null to leave translation to the player's client. */
    public static String forPlayer(ServerPlayer p) {
        String mode = AIConfig.REPLY_LANGUAGE.get().toLowerCase(Locale.ROOT);
        if (SUPPORTED.contains(mode)) return mode;
        if (!"auto".equals(mode)) return null;
        String s = p.getPersistentData().getString(TAG);
        return SUPPORTED.contains(s) ? s : null;
    }

    /** Remembers the language of a message addressed to companions ("auto" mode). */
    public static void noteMessage(ServerPlayer p, String text) {
        String lang = detect(text);
        if (lang != null) p.getPersistentData().putString(TAG, lang);
    }

    /** ru_ru if the text has Cyrillic letters, en_us if it has only Latin ones, null if it has no letters at all. */
    public static String detect(String text) {
        boolean latin = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CYRILLIC) return "ru_ru";
            if (c < 128 && Character.isLetter(c)) latin = true;
        }
        return latin ? "en_us" : null;
    }

    /** The prompt line that tells the language model which language to answer in. */
    public static String promptName(String lang) {
        return "ru_ru".equals(lang) ? "Russian" : "English";
    }

    public static Component localize(Component c, ServerPlayer p) {
        return localize(c, forPlayer(p));
    }

    /** Translates the mod's translatable parts of a component into {@code lang}; other parts are kept as they are. */
    public static Component localize(Component c, String lang) {
        if (lang == null) return c;
        MutableComponent out;
        if (c.getContents() instanceof TranslatableContents tc && LangLookup.get(lang, tc.getKey()) != null) {
            Object[] args = tc.getArgs();
            String[] strs = new String[args.length];
            for (int i = 0; i < args.length; i++) {
                strs[i] = args[i] instanceof Component a ? localize(a, lang).getString() : String.valueOf(args[i]);
            }
            out = Component.literal(format(LangLookup.get(lang, tc.getKey()), strs));
        } else {
            out = MutableComponent.create(c.getContents());
        }
        out.setStyle(c.getStyle());
        for (Component sib : c.getSiblings()) out.append(localize(sib, lang));
        return out;
    }

    /** Minecraft-style placeholders: %s, %1$s, %%. */
    static String format(String pattern, String[] args) {
        StringBuilder sb = new StringBuilder();
        int next = 0;
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch != '%' || i + 1 >= pattern.length()) {
                sb.append(ch);
                continue;
            }
            char n = pattern.charAt(i + 1);
            if (n == '%') {
                sb.append('%');
                i++;
            } else if (n == 's') {
                sb.append(next < args.length ? args[next] : "");
                next++;
                i++;
            } else if (Character.isDigit(n)) {
                int j = i + 1;
                while (j < pattern.length() && Character.isDigit(pattern.charAt(j))) j++;
                if (j + 1 < pattern.length() && pattern.charAt(j) == '$' && pattern.charAt(j + 1) == 's') {
                    int idx = Integer.parseInt(pattern.substring(i + 1, j)) - 1;
                    sb.append(idx >= 0 && idx < args.length ? args[idx] : "");
                    i = j + 1;
                } else {
                    sb.append(ch);
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** Keep the remembered language after death / returning from the End. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(TAG)) event.getEntity().getPersistentData().putString(TAG, old.getString(TAG));
    }
}

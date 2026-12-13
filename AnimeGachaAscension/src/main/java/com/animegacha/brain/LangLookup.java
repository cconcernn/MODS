package com.animegacha.brain;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Reads the mod's own language files from the jar on the server. The server only knows English translations, but the
 * brain needs localized character names (so "Леви, ..." works) and the character's own lines as style examples.
 */
public final class LangLookup {
    private static final Map<String, Map<String, String>> CACHE = new HashMap<>();

    private LangLookup() {}

    public static synchronized Map<String, String> lang(String code) {
        return CACHE.computeIfAbsent(code, c -> {
            Map<String, String> map = new HashMap<>();
            try (InputStream in = LangLookup.class.getResourceAsStream("/assets/animegacha/lang/" + c + ".json")) {
                if (in == null) return map;
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    if (e.getValue().isJsonPrimitive()) map.put(e.getKey(), e.getValue().getAsString());
                }
            } catch (Exception ignored) {
                // a broken resource only disables localized names; English still works
            }
            return map;
        });
    }

    public static String get(String code, String key) {
        return lang(code).get(key);
    }
}

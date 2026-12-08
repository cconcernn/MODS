package com.animegacha.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Lenient JSON accessors used by all data-driven definitions. */
public final class JsonUtil {
    private JsonUtil() {}

    public static String str(JsonObject o, String key, String def) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : def;
    }

    public static int integer(JsonObject o, String key, int def) {
        try {
            return o != null && o.has(key) ? o.get(key).getAsInt() : def;
        } catch (Exception e) {
            return def;
        }
    }

    public static long lng(JsonObject o, String key, long def) {
        try {
            return o != null && o.has(key) ? o.get(key).getAsLong() : def;
        } catch (Exception e) {
            return def;
        }
    }

    public static double dbl(JsonObject o, String key, double def) {
        try {
            return o != null && o.has(key) ? o.get(key).getAsDouble() : def;
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean bool(JsonObject o, String key, boolean def) {
        try {
            return o != null && o.has(key) ? o.get(key).getAsBoolean() : def;
        } catch (Exception e) {
            return def;
        }
    }

    public static JsonObject obj(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : new JsonObject();
    }

    public static JsonArray arr(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray();
    }

    public static List<String> strings(JsonObject o, String key) {
        List<String> out = new ArrayList<>();
        if (o == null || !o.has(key)) return out;
        JsonElement e = o.get(key);
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) out.add(x.getAsString());
        } else if (e.isJsonPrimitive()) {
            out.add(e.getAsString());
        }
        return out;
    }

    public static List<ResourceLocation> ids(JsonObject o, String key, String defaultNs) {
        List<ResourceLocation> out = new ArrayList<>();
        for (String s : strings(o, key)) {
            ResourceLocation rl = rl(s, defaultNs);
            if (rl != null) out.add(rl);
        }
        return out;
    }

    public static ResourceLocation rl(String s, String defaultNs) {
        if (s == null || s.isEmpty()) return null;
        return s.contains(":") ? ResourceLocation.tryParse(s) : ResourceLocation.tryBuild(defaultNs, s);
    }

    public static ResourceLocation rl(JsonObject o, String key, String defaultNs) {
        return rl(str(o, key, null), defaultNs);
    }

    public static Map<String, Double> doubleMap(JsonObject o, String key) {
        Map<String, Double> out = new LinkedHashMap<>();
        JsonObject m = obj(o, key);
        for (Map.Entry<String, JsonElement> e : m.entrySet()) {
            try {
                out.put(e.getKey(), e.getValue().getAsDouble());
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static Map<String, Integer> intMap(JsonObject o, String key) {
        Map<String, Integer> out = new LinkedHashMap<>();
        JsonObject m = obj(o, key);
        for (Map.Entry<String, JsonElement> e : m.entrySet()) {
            try {
                out.put(e.getKey(), e.getValue().getAsInt());
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static int color(JsonObject o, String key, int def) {
        if (o == null || !o.has(key)) return def;
        try {
            String s = o.get(key).getAsString();
            if (s.startsWith("#")) s = s.substring(1);
            return (int) Long.parseLong(s, 16);
        } catch (Exception e) {
            return def;
        }
    }
}

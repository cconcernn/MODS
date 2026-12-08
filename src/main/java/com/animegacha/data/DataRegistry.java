package com.animegacha.data;

import com.animegacha.AnimeGacha;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.*;
import java.util.function.BiFunction;

/**
 * Generic data-pack registry. The server loads JSON from {@code data/<ns>/<folder>/}; the raw JSON is synced to
 * clients and parsed with the same parser, so client and server always agree. Invalid files are skipped and logged,
 * never crash the game.
 */
public class DataRegistry<T> {
    private static final Gson GSON = new GsonBuilder().create();
    public final String folder;
    private final BiFunction<ResourceLocation, JsonObject, T> parser;
    private Map<ResourceLocation, T> entries = Map.of();
    private Map<ResourceLocation, String> raw = Map.of();

    public DataRegistry(String folder, BiFunction<ResourceLocation, JsonObject, T> parser) {
        this.folder = folder;
        this.parser = parser;
    }

    public T get(ResourceLocation id) {
        return id == null ? null : entries.get(id);
    }

    public boolean contains(ResourceLocation id) {
        return id != null && entries.containsKey(id);
    }

    public Collection<T> values() {
        return entries.values();
    }

    public Set<ResourceLocation> keys() {
        return entries.keySet();
    }

    public Map<ResourceLocation, String> raw() {
        return raw;
    }

    public int size() {
        return entries.size();
    }

    public void load(Map<ResourceLocation, String> json) {
        Map<ResourceLocation, T> out = new LinkedHashMap<>();
        Map<ResourceLocation, String> rawOut = new LinkedHashMap<>();
        List<ResourceLocation> sorted = new ArrayList<>(json.keySet());
        sorted.sort(Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation id : sorted) {
            String s = json.get(id);
            try {
                JsonObject o = JsonParser.parseString(s).getAsJsonObject();
                out.put(id, parser.apply(id, o));
                rawOut.put(id, s);
            } catch (Exception e) {
                AnimeGacha.LOGGER.error("Skipping invalid {} entry {}: {}", folder, id, e.toString());
            }
        }
        this.entries = Collections.unmodifiableMap(out);
        this.raw = Collections.unmodifiableMap(rawOut);
    }

    public SimpleJsonResourceReloadListener listener(Runnable afterLoad) {
        DataRegistry<T> self = this;
        return new SimpleJsonResourceReloadListener(GSON, folder) {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager rm, ProfilerFiller profiler) {
                Map<ResourceLocation, String> json = new HashMap<>();
                map.forEach((k, v) -> json.put(k, GSON.toJson(v)));
                self.load(json);
                AnimeGacha.LOGGER.info("Loaded {} {} definitions", self.size(), folder);
                afterLoad.run();
            }
        };
    }
}

package com.animegacha.gacha.banner;

import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * Banner loaded from {@code data/<ns>/gacha_banners/<id>.json}. The pool is built from selectors; no real-time rotation.
 */
public final class BannerDefinition {
    public final ResourceLocation id;
    public final String titleLiteral;
    public final ResourceLocation featured;
    public final boolean includeAll;
    public final Set<String> anime;
    public final Set<String> tags;
    public final Set<String> classes;
    public final Set<ResourceLocation> characters;
    public final Set<ResourceLocation> exclude;
    public final int minRarity;
    public final int maxRarity;
    public final String gender;
    public final double featuredShare;
    public final int color;
    public final int order;
    public final int singleCost;
    public final int tenCost;
    public final boolean enabled;
    public final String category;
    /** Pool used for a rolled rarity this banner has no character of (default: the standard banner). */
    public final ResourceLocation fillFrom;

    private BannerDefinition(ResourceLocation id, JsonObject o) {
        String ns = id.getNamespace();
        this.id = id;
        this.titleLiteral = JsonUtil.str(o, "title", null);
        this.featured = JsonUtil.rl(o, "featured", ns);
        JsonObject pool = JsonUtil.obj(o, "pool");
        this.includeAll = JsonUtil.bool(pool, "all", false);
        this.anime = new HashSet<>(JsonUtil.strings(pool, "anime"));
        this.tags = new HashSet<>(JsonUtil.strings(pool, "tags"));
        this.classes = new HashSet<>(JsonUtil.strings(pool, "classes"));
        this.characters = new HashSet<>(JsonUtil.ids(pool, "characters", ns));
        this.exclude = new HashSet<>(JsonUtil.ids(pool, "exclude", ns));
        this.minRarity = JsonUtil.integer(pool, "min_rarity", 2);
        this.maxRarity = JsonUtil.integer(pool, "max_rarity", 6);
        this.gender = JsonUtil.str(pool, "gender", "");
        this.featuredShare = JsonUtil.dbl(o, "featured_share", 0.5);
        this.color = JsonUtil.color(o, "color", 0x8A5CF6);
        this.order = JsonUtil.integer(o, "order", 100);
        this.singleCost = JsonUtil.integer(o, "single_cost", -1);
        this.tenCost = JsonUtil.integer(o, "ten_cost", -1);
        this.enabled = JsonUtil.bool(o, "enabled", true);
        this.category = JsonUtil.str(o, "category", "anime");
        String fill = JsonUtil.str(o, "fill_pool", "animegacha:standard");
        this.fillFrom = fill.equals("none") ? null : ResourceLocation.tryParse(fill);
    }

    public static BannerDefinition parse(ResourceLocation id, JsonObject o) {
        return new BannerDefinition(id, o);
    }

    public boolean matches(CharacterDefinition c) {
        if (c.hidden || !c.gacha) return false;
        if (exclude.contains(c.id)) return false;
        if (c.rarity < minRarity || c.rarity > maxRarity) return false;
        if (!gender.isEmpty() && !gender.equals(c.gender)) return false;
        if (characters.contains(c.id)) return true;
        if (includeAll) return true;
        if (anime.contains(c.anime)) return true;
        if (classes.contains(c.combatClass)) return true;
        for (String t : tags) if (c.tags.contains(t)) return true;
        return false;
    }

    public Component title() {
        String key = "banner." + id.getNamespace() + "." + id.getPath();
        return titleLiteral != null ? Component.translatableWithFallback(key, titleLiteral) : Component.translatable(key);
    }
}

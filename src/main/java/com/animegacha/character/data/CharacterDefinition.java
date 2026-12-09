package com.animegacha.character.data;

import com.animegacha.AnimeGacha;
import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * Fully data-driven description of a gacha character. Loaded from
 * {@code data/<namespace>/gacha_characters/<id>.json}. Adding a character requires no Java code.
 */
public final class CharacterDefinition {
    public final ResourceLocation id;
    public final String nameLiteral;
    public final String anime;
    public final int rarity;
    public final String gender;
    public final String combatClass;
    public final String element;
    public final Set<String> tags;
    public final String personality;
    public final CharacterStats baseStats;
    public final CharacterStats growth;
    public final List<ResourceLocation> abilities;
    public final List<ResourceLocation> passives;
    public final ResourceLocation ultimate;
    public final List<FormDefinition> forms;
    public final List<CostumeDefinition> costumes;
    public final ResourceLocation model;
    public final ResourceLocation texture;
    public final ResourceLocation animation;
    public final ResourceLocation portrait;
    public final Map<String, Integer> dialogue;
    public final int stories;
    public final boolean gacha;
    public final boolean hidden;
    public final List<InheritanceDefinition> inheritance;
    public final Set<ResourceLocation> likedGifts;
    public final Set<ResourceLocation> lovedGifts;
    public final float scale;
    public final int color;
    public final String role;

    private CharacterDefinition(ResourceLocation id, JsonObject o) {
        String ns = id.getNamespace();
        this.id = id;
        this.nameLiteral = JsonUtil.str(o, "name", null);
        this.anime = JsonUtil.str(o, "anime", "unknown");
        this.rarity = Math.max(2, Math.min(6, JsonUtil.integer(o, "rarity", 3)));
        this.gender = JsonUtil.str(o, "gender", "unknown");
        this.combatClass = JsonUtil.str(o, "combat_class", "warrior");
        this.element = JsonUtil.str(o, "element", "none");
        this.tags = new LinkedHashSet<>(JsonUtil.strings(o, "tags"));
        this.personality = JsonUtil.str(o, "personality", "calm");
        this.baseStats = CharacterStats.parse(JsonUtil.obj(o, "base_stats"), CharacterStats.DEFAULT_BASE);
        this.growth = CharacterStats.parse(JsonUtil.obj(o, "growth"), CharacterStats.DEFAULT_GROWTH);
        this.abilities = JsonUtil.ids(o, "abilities", ns);
        this.passives = JsonUtil.ids(o, "passives", ns);
        this.ultimate = JsonUtil.rl(o, "ultimate", ns);
        List<FormDefinition> f = new ArrayList<>();
        JsonUtil.arr(o, "forms").forEach(e -> f.add(FormDefinition.parse(e.getAsJsonObject(), ns)));
        if (f.stream().noneMatch(FormDefinition::isBase)) {
            f.add(0, new FormDefinition("base", null, null, 0, 0, Map.of(), List.of(), 0, "", 0xFFFFFF, "", false));
        }
        this.forms = List.copyOf(f);
        List<CostumeDefinition> c = new ArrayList<>();
        JsonUtil.arr(o, "costumes").forEach(e -> c.add(CostumeDefinition.parse(e.getAsJsonObject(), ns)));
        if (c.stream().noneMatch(x -> x.id().equals("default"))) {
            c.add(0, new CostumeDefinition("default", null, null, 0, 0, 0));
        }
        this.costumes = List.copyOf(c);
        String p = id.getPath();
        this.model = Objects.requireNonNullElse(JsonUtil.rl(o, "model", ns), new ResourceLocation(ns, "geo/character/" + p + ".geo.json"));
        this.texture = Objects.requireNonNullElse(JsonUtil.rl(o, "texture", ns), new ResourceLocation(ns, "textures/entity/character/" + p + ".png"));
        this.animation = Objects.requireNonNullElse(JsonUtil.rl(o, "animation", ns), new ResourceLocation(ns, "animations/character/" + p + ".animation.json"));
        this.portrait = JsonUtil.rl(o, "portrait", ns);
        this.dialogue = JsonUtil.intMap(o, "dialogue");
        this.stories = JsonUtil.integer(o, "stories", 0);
        JsonObject obtain = JsonUtil.obj(o, "obtain");
        this.gacha = JsonUtil.bool(obtain, "gacha", true);
        this.hidden = JsonUtil.bool(o, "hidden", false);
        List<InheritanceDefinition> inh = new ArrayList<>();
        JsonUtil.arr(o, "inheritance").forEach(e -> inh.add(InheritanceDefinition.parse(e.getAsJsonObject(), ns)));
        this.inheritance = List.copyOf(inh);
        JsonObject gifts = JsonUtil.obj(o, "gifts");
        this.likedGifts = new HashSet<>(JsonUtil.ids(gifts, "liked", "minecraft"));
        this.lovedGifts = new HashSet<>(JsonUtil.ids(gifts, "loved", "minecraft"));
        this.scale = (float) JsonUtil.dbl(o, "scale", 1.0);
        this.color = JsonUtil.color(o, "color", 0x9B6BFF);
        this.role = JsonUtil.str(o, "role", "combat");
    }

    public static CharacterDefinition parse(ResourceLocation id, JsonObject o) {
        return new CharacterDefinition(id, o);
    }

    public String translationBase() {
        return "character." + id.getNamespace() + "." + id.getPath();
    }

    public Component name() {
        return nameLiteral != null ? Component.translatableWithFallback(translationBase() + ".name", nameLiteral)
                : Component.translatable(translationBase() + ".name");
    }

    public Component bio() {
        return Component.translatable(translationBase() + ".bio");
    }

    public Component animeName() {
        return Component.translatable("anime." + AnimeGacha.MODID + "." + anime);
    }

    public Component className() {
        return Component.translatable("class." + AnimeGacha.MODID + "." + combatClass);
    }

    public FormDefinition form(String formId) {
        for (FormDefinition f : forms) if (f.id().equals(formId)) return f;
        return forms.get(0);
    }

    public CostumeDefinition costume(String cid) {
        for (CostumeDefinition c : costumes) if (c.id().equals(cid)) return c;
        return costumes.get(0);
    }

    public List<ResourceLocation> allActiveAbilities() {
        List<ResourceLocation> all = new ArrayList<>(abilities);
        if (ultimate != null) all.add(ultimate);
        return all;
    }
}

package com.animegacha.player.classes;

import com.animegacha.player.skills.SkillNode;
import com.animegacha.util.JsonUtil;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * A player combat class and its skill tree, loaded from {@code data/<ns>/gacha_classes/<id>.json}.
 * New classes need no Java code: nodes reference data-driven abilities and generic bonus keys.
 */
public final class ClassDefinition {
    public final ResourceLocation id;
    public final boolean available;
    public final int color;
    public final String icon;
    public final Map<String, Double> baseBonuses;
    public final List<SkillNode> nodes;
    private final Map<String, SkillNode> byId = new HashMap<>();

    private ClassDefinition(ResourceLocation id, JsonObject o) {
        this.id = id;
        this.available = JsonUtil.bool(o, "available", true);
        this.color = JsonUtil.color(o, "color", 0x9B6BFF);
        this.icon = JsonUtil.str(o, "icon", "?");
        this.baseBonuses = JsonUtil.doubleMap(o, "class_bonuses");
        List<SkillNode> n = new ArrayList<>();
        JsonUtil.arr(o, "nodes").forEach(e -> n.add(SkillNode.parse(e.getAsJsonObject(), id.getNamespace())));
        this.nodes = List.copyOf(n);
        for (SkillNode s : nodes) byId.put(s.id(), s);
    }

    public static ClassDefinition parse(ResourceLocation id, JsonObject o) {
        return new ClassDefinition(id, o);
    }

    public SkillNode node(String nodeId) {
        return byId.get(nodeId);
    }

    public Component name() {
        return Component.translatable("class." + id.getNamespace() + "." + id.getPath());
    }

    public Component description() {
        return Component.translatable("class." + id.getNamespace() + "." + id.getPath() + ".desc");
    }

    public String nodeKey(SkillNode n) {
        return "skill." + id.getNamespace() + "." + id.getPath() + "." + n.id();
    }
}

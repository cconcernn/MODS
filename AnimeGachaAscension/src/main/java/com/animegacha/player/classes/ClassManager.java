package com.animegacha.player.classes;

import com.animegacha.capability.AGCapabilities;
import com.animegacha.capability.PlayerData;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import com.animegacha.player.attributes.AttributeManager;
import com.animegacha.player.attributes.Stat;
import com.animegacha.player.rank.Rank;
import com.animegacha.player.skills.PlayerAbilities;
import com.animegacha.player.skills.SkillNode;
import com.animegacha.registry.ModItems;
import com.animegacha.util.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/** Class selection, skill tree unlocking and resets. All validation is server-side. */
public final class ClassManager {
    /** Rank that allows a second class. */
    public static final Rank SECOND_CLASS_RANK = Rank.A;

    private ClassManager() {}

    public static boolean choose(ServerPlayer player, ResourceLocation classId) {
        PlayerData d = AGCapabilities.get(player);
        ClassDefinition c = AGData.CLASSES.get(classId);
        if (c == null || !c.available) return false;
        if (d.level < AGConfig.CLASS_UNLOCK_LEVEL.get()) {
            player.displayClientMessage(Lang.tr("msg.class_level", AGConfig.CLASS_UNLOCK_LEVEL.get()), true);
            return false;
        }
        if (d.primaryClass == null) {
            d.primaryClass = classId;
        } else if (d.secondaryClass == null && !classId.equals(d.primaryClass) && d.rank.atLeast(SECOND_CLASS_RANK)) {
            d.secondaryClass = classId;
        } else {
            player.displayClientMessage(Lang.tr("msg.class_already"), true);
            return false;
        }
        d.markDirty();
        player.sendSystemMessage(Lang.tr("msg.class_chosen", c.name()).withStyle(s -> s.withColor(c.color)));
        AttributeManager.apply(player);
        return true;
    }

    /** Returns null if unlockable, otherwise a reason message. */
    public static Component checkNode(PlayerData d, ClassDefinition c, SkillNode n) {
        String key = PlayerAbilities.nodeKey(c.id, n.id());
        if (d.unlockedNodes.contains(key)) return Lang.tr("skill.reason.owned");
        if (!c.id.equals(d.primaryClass) && !c.id.equals(d.secondaryClass)) return Lang.tr("skill.reason.class");
        if (d.skillPoints < n.cost()) return Lang.tr("skill.reason.points", n.cost());
        if (d.level < n.level()) return Lang.tr("skill.reason.level", n.level());
        if (!d.rank.atLeast(Rank.byName(n.rank()))) return Lang.tr("skill.reason.rank", n.rank());
        for (String req : n.requires()) {
            if (!d.unlockedNodes.contains(PlayerAbilities.nodeKey(c.id, req))) return Lang.tr("skill.reason.requires", Component.translatable(c.nodeKey(c.node(req) == null ? n : c.node(req))));
        }
        for (Map.Entry<String, Integer> e : n.statRequirements().entrySet()) {
            Stat s = Stat.byName(e.getKey());
            if (s != null && d.stat(s) < e.getValue()) return Lang.tr("skill.reason.stat", s.name(), e.getValue());
        }
        if (n.companion() != null && d.character(n.companion()) == null) return Lang.tr("skill.reason.companion");
        if (n.quest() != null) {
            PlayerData.QuestState q = d.quests.get(n.quest());
            if (q == null || q.status < 1) return Lang.tr("skill.reason.quest");
        }
        return null;
    }

    public static boolean unlock(ServerPlayer player, ResourceLocation classId, String nodeId) {
        PlayerData d = AGCapabilities.get(player);
        ClassDefinition c = AGData.CLASSES.get(classId);
        if (c == null) return false;
        SkillNode n = c.node(nodeId);
        if (n == null) return false;
        Component reason = checkNode(d, c, n);
        if (reason != null) {
            player.displayClientMessage(reason, true);
            return false;
        }
        d.skillPoints -= n.cost();
        d.unlockedNodes.add(PlayerAbilities.nodeKey(c.id, n.id()));
        d.markDirty();
        if (n.ability() != null) autoSlot(d, n.ability());
        AttributeManager.apply(player);
        return true;
    }

    /** Puts a newly learned active ability into the first free unlocked slot. */
    public static void autoSlot(PlayerData d, ResourceLocation ability) {
        var def = AGData.ABILITIES.get(ability);
        if (def == null || def.passive) return;
        int slots = d.unlockedSlots(AGConfig.BASE_ABILITY_SLOTS.get(), AGConfig.MAX_ABILITY_SLOTS.get());
        for (int i = 0; i < slots; i++) if (ability.equals(d.abilitySlots[i])) return;
        for (int i = 0; i < slots; i++) {
            if (d.abilitySlots[i] == null) {
                d.abilitySlots[i] = ability;
                return;
            }
        }
    }

    public static boolean setSlot(ServerPlayer player, int slot, ResourceLocation ability) {
        PlayerData d = AGCapabilities.get(player);
        int slots = d.unlockedSlots(AGConfig.BASE_ABILITY_SLOTS.get(), AGConfig.MAX_ABILITY_SLOTS.get());
        if (slot < 0 || slot >= slots) return false;
        if (ability != null && !PlayerAbilities.available(d).contains(ability)) return false;
        if (ability != null) for (int i = 0; i < d.abilitySlots.length; i++) if (ability.equals(d.abilitySlots[i])) d.abilitySlots[i] = null;
        d.abilitySlots[slot] = ability;
        d.markDirty();
        return true;
    }

    /** Reset costs a Skill Reset Scroll, or crystals if none is carried. Admin reset is free. */
    public static boolean reset(ServerPlayer player, boolean free) {
        PlayerData d = AGCapabilities.get(player);
        if (!free) {
            boolean paid = false;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(ModItems.SKILL_RESET_SCROLL.get())) {
                    s.shrink(1);
                    paid = true;
                    break;
                }
            }
            if (!paid) {
                long cost = AGConfig.SKILL_RESET_CRYSTAL_COST.get();
                if (d.crystals < cost) {
                    player.displayClientMessage(Lang.tr("msg.reset_cost", cost), true);
                    return false;
                }
                d.crystals -= cost;
            }
        }
        int refund = 0;
        for (String key : d.unlockedNodes) {
            int slash = key.lastIndexOf('/');
            ClassDefinition c = AGData.CLASSES.get(ResourceLocation.tryParse(key.substring(0, Math.max(0, slash))));
            SkillNode n = c == null ? null : c.node(key.substring(slash + 1));
            refund += n == null ? 1 : n.cost();
        }
        d.skillPoints += refund;
        d.unlockedNodes.clear();
        for (int i = 0; i < d.abilitySlots.length; i++) {
            if (d.abilitySlots[i] != null && !d.learnedAbilities.contains(d.abilitySlots[i])) d.abilitySlots[i] = null;
        }
        d.markDirty();
        AttributeManager.apply(player);
        return true;
    }
}

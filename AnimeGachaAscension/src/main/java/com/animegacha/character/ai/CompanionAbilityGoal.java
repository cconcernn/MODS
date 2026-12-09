package com.animegacha.character.ai;

import com.animegacha.ability.AbilityDefinition;
import com.animegacha.ability.AbilityExecutor;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.config.AGConfig;
import com.animegacha.data.AGData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Uses the character's data-driven abilities in combat at a throttled interval. Never runs every tick:
 * an attempt happens at most every {@code aiAbilityInterval} ticks.
 */
public class CompanionAbilityGoal extends Goal {
    private final CompanionEntity mob;

    public CompanionAbilityGoal(CompanionEntity mob) {
        this.mob = mob;
        this.setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (mob.getMode() == CompanionMode.PASSIVE || mob.getMode() == CompanionMode.WAIT) return false;
        long now = mob.level().getGameTime();
        if (now < mob.nextAbilityTick) return false;
        LivingEntity target = mob.getTarget();
        boolean support = mob.getMode() == CompanionMode.SUPPORT;
        return (target != null && target.isAlive()) || (support && needsSupport());
    }

    private boolean needsSupport() {
        Player owner = mob.getOwnerPlayer();
        return owner != null && owner.getHealth() < owner.getMaxHealth() * 0.5F && owner.distanceToSqr(mob) < 12 * 12;
    }

    @Override
    public void start() {
        long now = mob.level().getGameTime();
        mob.nextAbilityTick = now + AGConfig.AI_ABILITY_INTERVAL.get() + mob.getRandom().nextInt(20);
        CharacterDefinition def = mob.definition();
        if (def == null) return;
        LivingEntity target = mob.getTarget();
        List<AbilityDefinition> options = new ArrayList<>();
        FormDefinition form = mob.currentForm();
        List<ResourceLocation> ids = new ArrayList<>(form != null && !form.abilities().isEmpty() ? form.abilities() : def.abilities);
        // ultimates are only considered when the fight is serious and bond allows
        boolean serious = mob.getHealth() < mob.getMaxHealth() * 0.6F || (target != null && target.getMaxHealth() >= 40);
        if (def.ultimate != null && (serious || mob.getRandom().nextInt(6) == 0) && (form == null || form.isBase())) ids.add(def.ultimate);
        for (ResourceLocation id : ids) {
            AbilityDefinition a = AGData.ABILITIES.get(id);
            if (a == null || a.passive) continue;
            if (!com.animegacha.character.progression.Progression.abilityUnlocked(def, id, mob.getCompanionLevel(), mob.ownerRank(), mob.isSealed())) continue;
            if (mob.abilityCooldowns.getOrDefault(id, 0L) > now) continue;
            if (!AbilityExecutor.companionCanUse(mob, a, target)) continue;
            options.add(a);
        }
        if (options.isEmpty()) return;
        AbilityDefinition chosen = options.get(mob.getRandom().nextInt(options.size()));
        AbilityExecutor.castCompanion(mob, chosen, target);
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}

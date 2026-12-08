package com.animegacha.ability.effects;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Illusion: mobs lose their target and stand confused. Players are never fully locked (the ability applies only a short,
 * light slowness instead, capped by config).
 */
public class GenjutsuEffect extends MobEffect {
    public GenjutsuEffect() {
        super(MobEffectCategory.HARMFUL, 0xB0102A);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }
}

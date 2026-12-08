package com.animegacha.ability;

/** A reusable ability behaviour. Parameters come from {@link AbilityDefinition}. */
@FunctionalInterface
public interface AbilityType {
    /** @return true if the ability actually happened (resources and cooldown are then consumed). */
    boolean execute(AbilityContext ctx);

    /** Whether an AI caster should use it now (range checks etc). */
    default boolean aiShouldUse(AbilityContext ctx) {
        return ctx.target != null && ctx.caster.distanceTo(ctx.target) <= ctx.def.range + 1.5;
    }
}

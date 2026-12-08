package com.animegacha.character.animation;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.ai.CompanionMode;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/**
 * Shared animation setup for every character. Animation names are the same in every
 * {@code animations/character/<id>.animation.json}: idle, walk, run, swim, jump, sit, attack, hurt, ability,
 * ultimate, transform, greet, victory, defeat.
 */
public final class CompanionAnimations {
    public static final String BASE = "base";
    public static final String ACTION = "action";

    public static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    public static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    public static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    public static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
    public static final RawAnimation JUMP = RawAnimation.begin().thenPlayAndHold("jump");
    public static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
    public static final String[] TRIGGERS = {"attack", "hurt", "ability", "ultimate", "transform", "greet", "victory", "defeat"};

    private CompanionAnimations() {}

    public static void register(CompanionEntity e, AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<CompanionEntity> base = new AnimationController<>(e, BASE, 4, state -> {
            CompanionEntity c = state.getAnimatable();
            if (c.isInWater()) return state.setAndContinue(SWIM);
            if (c.hasFlag(CompanionEntity.FLAG_SITTING) && !state.isMoving()) return state.setAndContinue(SIT);
            if (!c.onGround() && c.getDeltaMovement().y > 0.08 && !c.isDisplayOnly()) return state.setAndContinue(JUMP);
            if (state.isMoving()) {
                double speed = c.getDeltaMovement().horizontalDistanceSqr();
                return state.setAndContinue(speed > 0.03 || c.isAggressive() ? RUN : WALK);
            }
            return state.setAndContinue(IDLE);
        });
        AnimationController<CompanionEntity> action = new AnimationController<>(e, ACTION, 2, state -> PlayState.STOP);
        for (String t : TRIGGERS) action.triggerableAnim(t, RawAnimation.begin().thenPlay(t));
        controllers.add(base, action);
    }

    public static void clientTick(CompanionEntity e) {
        // client-only visual hooks (aura particles of forms)
        com.animegacha.character.transformation.TransformationManager.clientAura(e);
    }

    public static boolean isSitting(CompanionEntity e) {
        return e.getMode() == CompanionMode.WAIT;
    }
}

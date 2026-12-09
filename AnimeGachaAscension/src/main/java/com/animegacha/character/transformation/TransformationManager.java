package com.animegacha.character.transformation;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.animation.CompanionAnimations;
import com.animegacha.character.data.FormDefinition;
import com.animegacha.character.relationship.DialogueManager;
import com.animegacha.config.AGClientConfig;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

/**
 * Temporary forms. Forms only change synced form id + this entity's own base attributes, and always revert after
 * their duration — no irreversible stat changes.
 */
public final class TransformationManager {
    private TransformationManager() {}

    public static boolean canTransform(CompanionEntity e, String formId) {
        FormDefinition f = e.definition() == null ? null : e.definition().form(formId);
        if (f == null || f.isBase() || !f.id().equals(formId)) return false;
        if (!e.getForm().equals("base")) return false;
        if (e.getAwakening() < f.requiredAwakening()) return false;
        if (!com.animegacha.character.progression.Progression.formAllowed(e.definition(), f, e.getCompanionLevel(), e.ownerRank(), e.isSealed())) return false;
        return e.formCooldowns().getOrDefault(formId, 0L) <= e.level().getGameTime();
    }

    public static boolean transform(CompanionEntity e, String formId) {
        if (!canTransform(e, formId)) return false;
        FormDefinition f = e.definition().form(formId);
        e.setFormData(f.id());
        e.setFormTicks(Math.max(40, f.durationTicks()));
        e.recalcStats();
        e.heal(e.getMaxHealth() * 0.25F);
        e.triggerAnim(CompanionAnimations.ACTION, "transform");
        if (e.level() instanceof ServerLevel sl) {
            int c = f.auraColor();
            DustParticleOptions dust = new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F), 1.6F);
            sl.sendParticles(dust, e.getX(), e.getY() + 1, e.getZ(), 40, 0.6, 1.0, 0.6, 0.05);
            sl.sendParticles(ParticleTypes.FLASH, e.getX(), e.getY() + 1, e.getZ(), 1, 0, 0, 0, 0);
            sl.playSound(null, e.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.NEUTRAL, 0.9F, 0.8F);
        }
        if (e.getOwnerPlayer() instanceof ServerPlayer sp) DialogueManager.event(e, sp, "transform", 0);
        return true;
    }

    public static void revert(CompanionEntity e) {
        String old = e.getForm();
        FormDefinition f = e.currentForm();
        e.setFormData("base");
        e.setFormTicks(0);
        if (f != null) e.formCooldowns().put(old, e.level().getGameTime() + Math.max(0, f.cooldownTicks()));
        e.recalcStats();
        if (e.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 15, 0.4, 0.6, 0.4, 0.02);
        }
    }

    public static void tick(CompanionEntity e) {
        if (!"base".equals(e.getForm())) {
            int t = e.getFormTicks();
            if (t <= 1) revert(e);
            else e.setFormTicks(t - 1);
        }
    }

    /** Client-side aura particles for non-base forms; limited to one particle every few ticks. */
    public static void clientAura(CompanionEntity e) {
        if ("base".equals(e.getForm()) || e.isDisplayOnly()) return;
        double mult = AGClientConfig.CLIENT_PARTICLES.get();
        if (mult <= 0 || e.tickCount % Math.max(1, (int) (4 / mult)) != 0) return;
        FormDefinition f = e.currentForm();
        if (f == null) return;
        int c = f.auraColor();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F), 1.0F);
        e.level().addParticle(dust, e.getRandomX(0.6), e.getRandomY(), e.getRandomZ(0.6), 0, 0.05, 0);
    }
}

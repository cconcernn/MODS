package com.animegacha.client.renderer;

import com.animegacha.AnimeGacha;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.CostumeDefinition;
import com.animegacha.character.data.FormDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import com.animegacha.config.AGClientConfig;
import com.animegacha.util.HeadLook;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Resolves model / texture / animation per entity from character data (form overrides costume overrides base).
 * Missing resources fall back to a generic model so a broken character pack can never crash rendering.
 */
public class CompanionModel extends GeoModel<CompanionEntity> {
    /** -Danimegacha.debugHead=true logs the head angles (for diagnosing model packs). */
    private static final boolean DEBUG = Boolean.getBoolean("animegacha.debugHead");
    public static final ResourceLocation FALLBACK_MODEL = new ResourceLocation(AnimeGacha.MODID, "geo/character/fallback.geo.json");
    public static final ResourceLocation FALLBACK_TEXTURE = new ResourceLocation(AnimeGacha.MODID, "textures/entity/character/fallback.png");
    public static final ResourceLocation FALLBACK_ANIMATION = new ResourceLocation(AnimeGacha.MODID, "animations/character/fallback.animation.json");

    @Override
    public ResourceLocation getModelResource(CompanionEntity e) {
        CharacterDefinition def = e.definition();
        if (def == null) return FALLBACK_MODEL;
        ResourceLocation r = def.model;
        CostumeDefinition c = def.costume(e.getCostume());
        if (c.model() != null) r = c.model();
        FormDefinition f = def.form(e.getForm());
        if (f.model() != null) r = f.model();
        return GeckoLibCache.getBakedModels().containsKey(r) ? r : FALLBACK_MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CompanionEntity e) {
        CharacterDefinition def = e.definition();
        if (def == null) return FALLBACK_TEXTURE;
        ResourceLocation r = def.texture;
        CostumeDefinition c = def.costume(e.getCostume());
        if (c.texture() != null) r = c.texture();
        FormDefinition f = def.form(e.getForm());
        if (f.texture() != null) r = f.texture();
        return r;
    }

    @Override
    public ResourceLocation getAnimationResource(CompanionEntity e) {
        CharacterDefinition def = e.definition();
        ResourceLocation r = def == null ? FALLBACK_ANIMATION : def.animation;
        return GeckoLibCache.getBakedAnimations().containsKey(r) ? r : FALLBACK_ANIMATION;
    }

    /**
     * Head look. GeckoLib 4 marks a bone as "changed" whenever {@code setRotX/Y} is called, and then skips its
     * reset on the next frame if the playing animation does not animate that bone (walk/run/attack do not animate
     * the head). Adding the look angle to the head's current rotation therefore accumulated every frame and made
     * the head spin while moving. Now the look angle is written as an ABSOLUTE value to a dedicated "neck" bone
     * that no animation uses, so head keyframes (idle, hurt, ultimate...) still play on top of it.
     * Models without a neck bone (older or third-party packs) get the absolute look rotation on the head instead.
     */
    @Override
    public void setCustomAnimations(CompanionEntity e, long instanceId, AnimationState<CompanionEntity> state) {
        super.setCustomAnimations(e, instanceId, state);
        GeoBone bone = getBone("neck").orElse(null);
        if (bone == null) bone = getBone("head").orElse(null);
        if (bone == null) return;
        float baseX = bone.getInitialSnapshot().getRotX();
        float baseY = bone.getInitialSnapshot().getRotY();
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (data == null || e.isDisplayOnly()) {
            // bones are shared between all entities using this model: always write, never leave another entity's angle
            bone.setRotX(baseX);
            bone.setRotY(baseY);
            return;
        }
        float[] t = HeadLook.target(data.netHeadYaw(), data.headPitch(), state.isMoving(), e.isAggressive(),
                AGClientConfig.HEAD_YAW_LIMIT.get().floatValue(), AGClientConfig.HEAD_PITCH_LIMIT.get().floatValue());
        double now = e.tickCount + state.getPartialTick();
        double dt = e.lookTime < 0 ? 20 : now - e.lookTime;
        e.lookTime = now;
        double rate = AGClientConfig.HEAD_TURN_RATE.get();
        e.lookYaw = HeadLook.approach(e.lookYaw, t[0], dt, rate);
        e.lookPitch = HeadLook.approach(e.lookPitch, t[1], dt, rate);
        if (DEBUG && e.tickCount % 10 == 0) AnimeGacha.LOGGER.info("[head] id={} bone={} target=({},{}) applied=({},{}) moving={} combat={}",
                e.getId(), bone.getName(), t[0], t[1], e.lookYaw, e.lookPitch, state.isMoving(), e.isAggressive());
        bone.setRotX(baseX + e.lookPitch * Mth.DEG_TO_RAD);
        bone.setRotY(baseY + e.lookYaw * Mth.DEG_TO_RAD);
    }
}

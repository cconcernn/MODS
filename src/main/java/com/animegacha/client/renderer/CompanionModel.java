package com.animegacha.client.renderer;

import com.animegacha.AnimeGacha;
import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.animegacha.character.data.CostumeDefinition;
import com.animegacha.character.data.FormDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Resolves model / texture / animation per entity from character data (form overrides costume overrides base).
 * Missing resources fall back to a generic model so a broken character pack can never crash rendering.
 */
public class CompanionModel extends GeoModel<CompanionEntity> {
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

    @Override
    public void setCustomAnimations(CompanionEntity e, long instanceId, AnimationState<CompanionEntity> state) {
        super.setCustomAnimations(e, instanceId, state);
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (data == null || e.isDisplayOnly()) return;
        getBone("head").ifPresent(head -> {
            head.setRotX(head.getRotX() + data.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(head.getRotY() + data.netHeadYaw() * Mth.DEG_TO_RAD);
        });
    }
}

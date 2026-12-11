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
    /** Facial expression bones of the 1.2.0 models (one is visible at a time). Models without them are unaffected. */
    public static final String[] EXPRESSIONS = {"neutral", "smile", "angry", "surprised", "hurt", "blink"};
    private static final String[] EXPRESSION_BONES = {"face_neutral", "face_smile", "face_angry", "face_surprised", "face_hurt", "face_blink"};
    /** Weapon bones: "weapon_hand*" are shown while the weapon is drawn, "weapon_stowed*" while it is sheathed. */
    private static final String[] HAND_BONES = {"weapon_hand", "weapon_hand_l"};
    private static final String[] STOWED_BONES = {"weapon_stowed", "weapon_stowed_l"};
    /** Studio / preview overrides (client only, set around a single render call). */
    public static String previewExpression;
    public static Boolean previewWeapon;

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
        applyFace(e, instanceId);
        applyWeapon(e, instanceId);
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

    /** Name of the triggered action animation that is playing right now (attack, hurt, ability...), or "". */
    private static String action(CompanionEntity e, long instanceId) {
        try {
            var manager = e.getAnimatableInstanceCache().getManagerForId(instanceId);
            var controller = manager.getAnimationControllers().get(com.animegacha.character.animation.CompanionAnimations.ACTION);
            if (controller == null || !controller.isPlayingTriggeredAnimation()) return "";
            var current = controller.getCurrentAnimation();
            return current == null ? "" : current.animation().name();
        } catch (RuntimeException ex) {
            return "";
        }
    }

    /**
     * Picks the facial expression: hurt while taking damage or defeated, surprised right after being summoned or while
     * transforming, smile when greeting / celebrating / sitting, angry in combat, otherwise neutral with a short
     * blink every few seconds. Bones are shared by every entity using the model, so all of them are written each frame.
     */
    static String expression(CompanionEntity e, String action) {
        if (previewExpression != null) return previewExpression;
        if (e.isDisplayOnly()) return "neutral";
        if (e.hurtTime > 0 || "hurt".equals(action) || "defeat".equals(action)) return "hurt";
        if ("transform".equals(action) || e.tickCount < 30) return "surprised";
        if ("greet".equals(action) || "victory".equals(action) || e.hasFlag(CompanionEntity.FLAG_SITTING)) return "smile";
        if (e.isAggressive() || "attack".equals(action) || "ability".equals(action) || "ultimate".equals(action)) return "angry";
        // blink: 3 ticks every ~4 s, offset per entity so a group does not blink in sync
        return (e.tickCount + e.getId() * 37) % 83 < 3 ? "blink" : "neutral";
    }

    /**
     * Studio previews render one entity several times per frame, but GeckoLib runs setCustomAnimations only once per
     * frame and instance, so the preview flags are also written straight to the bones before each render.
     */
    public void applyPreview() {
        for (int i = 0; i < EXPRESSIONS.length; i++) {
            final boolean show = EXPRESSIONS[i].equals(previewExpression == null ? "neutral" : previewExpression);
            getBone(EXPRESSION_BONES[i]).ifPresent(b -> b.setHidden(!show));
        }
        final boolean drawn = previewWeapon != null && previewWeapon;
        for (String n : HAND_BONES) getBone(n).ifPresent(b -> b.setHidden(!drawn));
        for (String n : STOWED_BONES) getBone(n).ifPresent(b -> b.setHidden(drawn));
    }

    private void applyFace(CompanionEntity e, long instanceId) {
        GeoBone first = getBone(EXPRESSION_BONES[0]).orElse(null);
        if (first == null) return;
        String ex = expression(e, action(e, instanceId));
        for (int i = 0; i < EXPRESSIONS.length; i++) {
            GeoBone b = i == 0 ? first : getBone(EXPRESSION_BONES[i]).orElse(null);
            if (b != null) b.setHidden(!EXPRESSIONS[i].equals(ex));
        }
    }

    /** The character's own weapon is drawn in combat (and while attacking) unless an equipped item is held. */
    private void applyWeapon(CompanionEntity e, long instanceId) {
        boolean drawn;
        if (previewWeapon != null) drawn = previewWeapon;
        else if (e.isDisplayOnly()) drawn = false;
        else {
            String a = action(e, instanceId);
            drawn = e.getMainHandItem().isEmpty() && (e.isAggressive() || "attack".equals(a) || "ability".equals(a) || "ultimate".equals(a));
            if (DEBUG && e.tickCount % 10 == 0) AnimeGacha.LOGGER.info("[weapon] id={} aggressive={} action='{}' mainHandEmpty={} drawn={}",
                    e.getId(), e.isAggressive(), a, e.getMainHandItem().isEmpty(), drawn);
        }
        for (String n : HAND_BONES) getBone(n).ifPresent(b -> b.setHidden(!drawn));
        for (String n : STOWED_BONES) getBone(n).ifPresent(b -> b.setHidden(drawn));
    }
}

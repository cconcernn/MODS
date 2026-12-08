package com.animegacha.client.renderer;

import com.animegacha.character.CompanionEntity;
import com.animegacha.character.data.CharacterDefinition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

/** One renderer for all characters. Equipped items render on the "item_right"/"item_left" bones. */
public class CompanionRenderer extends GeoEntityRenderer<CompanionEntity> {
    public CompanionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CompanionModel());
        this.shadowRadius = 0.45F;
        addRenderLayer(new BlockAndItemGeoLayer<>(this) {
            @Override
            protected ItemStack getStackForBone(GeoBone bone, CompanionEntity e) {
                return switch (bone.getName()) {
                    case "item_right" -> e.getMainHandItem();
                    case "item_left" -> e.getOffhandItem();
                    default -> null;
                };
            }

            @Override
            protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, CompanionEntity e) {
                return bone.getName().equals("item_left") ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            }

            @Override
            protected void renderStackForBone(PoseStack ps, GeoBone bone, ItemStack stack, CompanionEntity e, MultiBufferSource buf, float partial, int light, int overlay) {
                ps.mulPose(Axis.XP.rotationDegrees(-90F));
                super.renderStackForBone(ps, bone, stack, e, buf, partial, light, overlay);
            }
        });
    }

    @Override
    public void render(CompanionEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        CharacterDefinition def = e.definition();
        float s = def == null ? 1F : def.scale;
        ps.pushPose();
        if (s != 1F) ps.scale(s, s, s);
        super.render(e, yaw, partial, ps, buf, light);
        ps.popPose();
    }
}

package com.github.yajatkaul.mega_showdown.render.accessories;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.wispforest.accessories.api.AccessoriesStorageLookup;
import io.wispforest.accessories.api.client.AccessoryRenderState;
import io.wispforest.accessories.api.client.renderers.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotPath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class HeadRenderer implements AccessoryRenderer {
    private static final ContextKey<RenderData> RENDER_DATA = ContextKey.vanilla("mega_showdown_head_render_data");

    @Override
    public void extractRenderState(
            ItemStack stack,
            SlotPath path,
            AccessoriesStorageLookup storageLookup,
            LivingEntity entity,
            LivingEntityRenderState entityRenderState,
            AccessoryRenderState accessoryRenderState
    ) {
        ItemStackRenderState itemRenderState = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(itemRenderState, stack, ItemDisplayContext.HEAD, entity);
        boolean hasHeadArmor = !entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        accessoryRenderState.setStateData(RENDER_DATA, new RenderData(itemRenderState, hasHeadArmor));
    }

    @Override
    public <S extends LivingEntityRenderState> void render(
            AccessoryRenderState accessoryRenderState,
            S entityRenderState,
            EntityModel<S> model,
            PoseStack poseStack,
            SubmitNodeCollector collector
    ) {
        RenderData data = accessoryRenderState.getStateData(RENDER_DATA);
        if (data == null) return;

        poseStack.pushPose();
        float zAxis = data.hasHeadArmor ? -0.05f : 0.0f;
        if (model instanceof HumanoidModel<?> humanoidModel) {
            humanoidModel.head.translateAndRotate(poseStack);
        } else {
            poseStack.translate(0.0f, 0.25f, zAxis);
        }

        poseStack.translate(0.0f, -0.25f, zAxis);
        poseStack.scale(0.625f, 0.625f, 0.625f);
        poseStack.rotate(Axis.YP.rotationDegrees(180));
        poseStack.rotate(Axis.XP.rotationDegrees(180));
        data.itemRenderState.submit(poseStack, collector, entityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private record RenderData(ItemStackRenderState itemRenderState, boolean hasHeadArmor) {}
}

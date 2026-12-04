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

public class RightLegRenderer implements AccessoryRenderer {
    private static final ContextKey<RenderData> RENDER_DATA = ContextKey.vanilla("mega_showdown_right_leg_render_data");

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
        Minecraft.getInstance().getItemModelResolver().updateForLiving(itemRenderState, stack, ItemDisplayContext.NONE, entity);
        boolean hasLegArmor = !entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
        accessoryRenderState.setStateData(RENDER_DATA, new RenderData(itemRenderState, hasLegArmor));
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
        if (model instanceof HumanoidModel<?> humanoidModel) {
            humanoidModel.rightLeg.translateAndRotate(poseStack);
        }
        poseStack.rotate(Axis.ZP.rotationDegrees(180));
        if (data.hasLegArmor) {
            poseStack.scale(1.2f, 1.2f, 1.2f);
        }

        data.itemRenderState.submit(poseStack, collector, entityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private record RenderData(ItemStackRenderState itemRenderState, boolean hasLegArmor) {}
}

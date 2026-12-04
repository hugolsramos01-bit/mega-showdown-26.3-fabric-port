package com.github.yajatkaul.mega_showdown.render.accessories;

import com.github.yajatkaul.mega_showdown.tag.MegaShowdownTags;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.wispforest.accessories.api.AccessoriesStorageLookup;
import io.wispforest.accessories.api.client.AccessoryRenderState;
import io.wispforest.accessories.api.client.renderers.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotPath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class LowOffHandRenderer implements AccessoryRenderer {
    private static final ContextKey<RenderData> RENDER_DATA = ContextKey.vanilla("mega_showdown_low_offhand_render_data");

    @Override
    public void extractRenderState(
            ItemStack stack,
            SlotPath path,
            AccessoriesStorageLookup storageLookup,
            LivingEntity entity,
            LivingEntityRenderState entityRenderState,
            AccessoryRenderState accessoryRenderState
    ) {
        ItemStack usedItem = entity.getItemInHand(entity.getUsedItemHand());
        HumanoidArm offHandArm = entity.getMainArm() == HumanoidArm.RIGHT ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        boolean render = !usedItem.is(MegaShowdownTags.Items.MEGA_BRACELET);
        ItemDisplayContext displayContext = offHandArm == HumanoidArm.LEFT
                ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        ItemStackRenderState itemRenderState = new ItemStackRenderState();
        if (render) {
            Minecraft.getInstance().getItemModelResolver().updateForLiving(itemRenderState, stack, displayContext, entity);
        }
        accessoryRenderState.setStateData(RENDER_DATA, new RenderData(itemRenderState, render, offHandArm));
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
        if (data == null || !data.render) return;

        poseStack.pushPose();
        if (model instanceof ArmedModel armedModel) {
            armedModel.translateToHand(entityRenderState, data.offHandArm, poseStack);
            poseStack.rotate(Axis.XP.rotationDegrees(-90.0f));
            poseStack.rotate(Axis.YP.rotationDegrees(180.0f));
            float handX = data.offHandArm == HumanoidArm.RIGHT ? 1.0f / 16.0f : -1.0f / 16.0f;
            poseStack.translate(handX, 1.0f / 8.0f, -10.0f / 16.0f);
        }

        data.itemRenderState.submit(poseStack, collector, entityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private record RenderData(ItemStackRenderState itemRenderState, boolean render, HumanoidArm offHandArm) {}
}

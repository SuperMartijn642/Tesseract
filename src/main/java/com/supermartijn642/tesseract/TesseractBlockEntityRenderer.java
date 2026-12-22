package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.util.Holder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity,Holder<Boolean>> {

    @Override
    public Holder<Boolean> createStateHolder(){
        return new Holder<>(false);
    }

    @Override
    public void updateState(Holder<Boolean> state, TesseractBlockEntity entity, UpdateContext context){
        state.set(entity.renderOn());
    }

    @Override
    public void submit(SubmitNodeCollector output, Holder<Boolean> state, RenderContext context){
        if(!state.get())
            return;

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();

        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(0.65f, 0.65f, 0.65f);
        poseStack.translate(-0.5, -0.5, -0.5);

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        AbstractEndPortalRenderer.submitSpecial(RenderTypes.endPortal(), poseStack, output, 0);

        poseStack.popPose();
    }
}

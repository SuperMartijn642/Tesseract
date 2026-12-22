package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.util.Holder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.core.Direction;

import java.util.EnumSet;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity,Holder<Boolean>> {

    private PortalRenderer portalRenderer;
    private EndPortalRenderState portalState;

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

        if(this.portalRenderer == null){
            this.portalRenderer = new PortalRenderer();
            this.portalState = new EndPortalRenderState();
            this.portalState.facesToShow = EnumSet.allOf(Direction.class);
            this.portalState.lightCoords = LightTexture.FULL_BRIGHT;
        }

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();

        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(0.65f, 0.65f, 0.65f);
        poseStack.translate(-0.5, -0.5, -0.5);

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        this.portalRenderer.submit(this.portalState, poseStack, output, context.cameraRenderState());

        poseStack.popPose();
    }

    private static class PortalRenderer extends TheEndPortalRenderer {

        @Override
        protected float getOffsetUp(){
            return 1;
        }

        @Override
        protected float getOffsetDown(){
            return 0;
        }
    }
}

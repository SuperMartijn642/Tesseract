package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.util.Holder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import java.util.EnumSet;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity,Holder<Boolean>> {

    private static final RenderType STATIC_RENDER_TYPE = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath("tesseract", "textures/blocks/center.png"));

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

        if(TesseractConfig.staticPortalTexture.get())
            output.submitCustomGeometry(poseStack, STATIC_RENDER_TYPE, TesseractBlockEntityRenderer::renderStaticCube);
        else{
            // Use vanilla's renderer, since shader mods replace the end portal rendering in there
            this.portalRenderer.submit(this.portalState, poseStack, output, context.cameraRenderState());
        }

        poseStack.popPose();
    }

    private static void renderStaticCube(PoseStack.Pose pose, VertexConsumer builder){
        renderStaticFace(pose, builder, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1);
        renderStaticFace(pose, builder, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 0, -1);
        renderStaticFace(pose, builder, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 0, 0);
        renderStaticFace(pose, builder, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, -1, 0, 0);
        renderStaticFace(pose, builder, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 0, -1, 0);
        renderStaticFace(pose, builder, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0, 0, 1, 0);
    }

    private static void renderStaticFace(PoseStack.Pose pose, VertexConsumer builder, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float normalX, float normalY, float normalZ){
        renderStaticVertex(pose, builder, x1, y1, z1, 0, 1, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x2, y2, z2, 1, 1, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x3, y3, z3, 1, 0, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x4, y4, z4, 0, 0, normalX, normalY, normalZ);
    }

    private static void renderStaticVertex(PoseStack.Pose pose, VertexConsumer builder, float x, float y, float z, float u, float v, float normalX, float normalY, float normalZ){
        builder.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, normalX, normalY, normalZ);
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

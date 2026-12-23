package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.util.Holder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity,Holder<Boolean>> {

    private static final RenderType STATIC_RENDER_TYPE = RenderTypes.entitySolid(Identifier.fromNamespaceAndPath("tesseract", "textures/blocks/center.png"));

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

        if(TesseractConfig.staticPortalTexture.get())
            output.submitCustomGeometry(poseStack, STATIC_RENDER_TYPE, TesseractBlockEntityRenderer::renderStaticCube);
        else{
            // Use vanilla's renderer, since shader mods replace the end portal rendering in there
            AbstractEndPortalRenderer.submitSpecial(RenderTypes.endPortal(), poseStack, output, 0);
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
        builder.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, normalX, normalY, normalZ);
    }
}

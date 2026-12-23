package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

    private static final RenderType STATIC_RENDER_TYPE = RenderType.entitySolid(ResourceLocation.fromNamespaceAndPath("tesseract", "textures/blocks/center.png"));

    private TheEndPortalRenderer<TheEndPortalBlockEntity> portalRenderer;
    private TheEndPortalBlockEntity portalEntity;

    @Override
    public void render(TesseractBlockEntity entity, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int combinedLight, int combinedOverlay){
        if(!entity.renderOn())
            return;

        if(this.portalRenderer == null){
            this.portalRenderer = new PortalRenderer();
            this.portalEntity = new PortalBlockEntity();
        }

        poseStack.pushPose();

        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.scale(0.65f, 0.65f, 0.65f);
        poseStack.translate(-0.5, -0.5, -0.5);

        if(TesseractConfig.staticPortalTexture.get())
            renderStaticCube(poseStack.last(), bufferSource.getBuffer(STATIC_RENDER_TYPE));
        else{
            // Use vanilla's renderer, since shader mods replace the end portal rendering in there
            this.portalRenderer.render(this.portalEntity, partialTicks, poseStack, bufferSource, combinedLight, combinedOverlay, ClientUtils.getMinecraft().gameRenderer.getMainCamera().getPosition());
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

    private static class PortalRenderer extends TheEndPortalRenderer<TheEndPortalBlockEntity> {

        public PortalRenderer(){
            // Vanilla doesn't use the context
            super(null);
        }

        @Override
        protected float getOffsetUp(){
            return 1;
        }

        @Override
        protected float getOffsetDown(){
            return 0;
        }
    }

    private static class PortalBlockEntity extends TheEndPortalBlockEntity {

        public PortalBlockEntity(){
            super(BlockPos.ZERO, Blocks.END_PORTAL.defaultBlockState());
        }

        @Override
        public boolean shouldRenderFace(Direction direction){
            return true;
        }
    }
}

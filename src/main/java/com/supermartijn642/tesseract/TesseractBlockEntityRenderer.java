package com.supermartijn642.tesseract;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.EndPortalTileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.EndPortalTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

    private static final RenderType STATIC_RENDER_TYPE = RenderType.entitySolid(new ResourceLocation("tesseract", "textures/blocks/center.png"));

    private PortalRenderer portalRenderer;
    private EndPortalTileEntity portalEntity;

    @Override
    public void render(TesseractBlockEntity entity, float partialTicks, MatrixStack poseStack, IRenderTypeBuffer bufferSource, int combinedLight, int combinedOverlay){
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
            this.portalRenderer.squaredDistance = entity.getBlockPos().distSqr(TileEntityRendererDispatcher.instance.camera.getPosition(), true);
            this.portalRenderer.render(this.portalEntity, partialTicks, poseStack, bufferSource, combinedLight, combinedOverlay);
        }

        poseStack.popPose();
    }

    private static void renderStaticCube(MatrixStack.Entry pose, IVertexBuilder builder){
        renderStaticFace(pose, builder, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1);
        renderStaticFace(pose, builder, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 0, -1);
        renderStaticFace(pose, builder, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 0, 0);
        renderStaticFace(pose, builder, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, -1, 0, 0);
        renderStaticFace(pose, builder, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 0, -1, 0);
        renderStaticFace(pose, builder, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0, 0, 1, 0);
    }

    private static void renderStaticFace(MatrixStack.Entry pose, IVertexBuilder builder, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float normalX, float normalY, float normalZ){
        renderStaticVertex(pose, builder, x1, y1, z1, 0, 1, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x2, y2, z2, 1, 1, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x3, y3, z3, 1, 0, normalX, normalY, normalZ);
        renderStaticVertex(pose, builder, x4, y4, z4, 0, 0, normalX, normalY, normalZ);
    }

    private static void renderStaticVertex(MatrixStack.Entry pose, IVertexBuilder builder, float x, float y, float z, float u, float v, float normalX, float normalY, float normalZ){
        builder.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880).normal(pose.normal(), normalX, normalY, normalZ).endVertex();
    }

    private static class PortalRenderer extends EndPortalTileEntityRenderer<EndPortalTileEntity> {

        private double squaredDistance;

        public PortalRenderer(){
            super(TileEntityRendererDispatcher.instance);
        }

        @Override
        protected int getPasses(double distance){
            // Vanilla takes the distance from the dummy's position, so use the distance to the tesseract
            // Tesseracts are much smaller than end portals, so reduce the layers at a third of vanilla's distances
            return super.getPasses(this.squaredDistance * 9);
        }

        @Override
        protected float getOffset(){
            return 1;
        }
    }

    private static class PortalBlockEntity extends EndPortalTileEntity {

        @Override
        public boolean shouldRenderFace(Direction direction){
            return true;
        }
    }
}

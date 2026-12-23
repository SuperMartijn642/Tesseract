package com.supermartijn642.tesseract;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.tileentity.EndPortalTileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.EndPortalTileEntity;
import net.minecraft.util.Direction;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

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

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        this.portalRenderer.squaredDistance = entity.getBlockPos().distSqr(TileEntityRendererDispatcher.instance.camera.getPosition(), true);
        this.portalRenderer.render(this.portalEntity, partialTicks, poseStack, bufferSource, combinedLight, combinedOverlay);

        poseStack.popPose();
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

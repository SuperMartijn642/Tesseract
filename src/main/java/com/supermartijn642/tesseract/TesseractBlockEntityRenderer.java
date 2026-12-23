package com.supermartijn642.tesseract;

import com.mojang.blaze3d.platform.GlStateManager;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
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
    public void render(TesseractBlockEntity entity, float partialTicks, int combinedOverlay){
        if(!entity.renderOn())
            return;

        if(this.portalRenderer == null){
            this.portalRenderer = new PortalRenderer();
            this.portalRenderer.init(TileEntityRendererDispatcher.instance);
            this.portalEntity = new PortalBlockEntity();
        }

        GlStateManager.pushMatrix();

        GlStateManager.translated(0.5, 0.5, 0.5);
        GlStateManager.scaled(0.65, 0.65, 0.65);
        GlStateManager.translated(-0.5, -0.5, -0.5);

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        this.portalRenderer.squaredDistance = entity.getBlockPos().distSqr(TileEntityRendererDispatcher.xOff, TileEntityRendererDispatcher.yOff, TileEntityRendererDispatcher.zOff, false);
        this.portalRenderer.render(this.portalEntity, 0, 0, 0, partialTicks, combinedOverlay);

        GlStateManager.popMatrix();
    }

    private static class PortalRenderer extends EndPortalTileEntityRenderer {

        private double squaredDistance;

        @Override
        protected int getPasses(double distance){
            // The position passed to vanilla is always zero, so use the distance to the tesseract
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

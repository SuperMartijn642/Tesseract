package com.supermartijn642.tesseract;

import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityEndPortalRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.EnumFacing;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

    private PortalRenderer portalRenderer;
    private TileEntityEndPortal portalEntity;

    @Override
    public void render(TesseractBlockEntity entity, float partialTicks, int combinedOverlay, float alpha){
        if(!entity.renderOn())
            return;

        if(this.portalRenderer == null){
            this.portalRenderer = new PortalRenderer();
            this.portalRenderer.setRendererDispatcher(TileEntityRendererDispatcher.instance);
            this.portalEntity = new PortalBlockEntity();
        }

        GlStateManager.pushMatrix();

        GlStateManager.translate(0.5, 0.5, 0.5);
        GlStateManager.scale(0.65, 0.65, 0.65);
        GlStateManager.translate(-0.5, -0.5, -0.5);

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        this.portalRenderer.squaredDistance = entity.getPos().distanceSq(TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ);
        this.portalRenderer.render(this.portalEntity, 0, 0, 0, partialTicks, combinedOverlay, alpha);

        GlStateManager.popMatrix();
    }

    private static class PortalRenderer extends TileEntityEndPortalRenderer {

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

    private static class PortalBlockEntity extends TileEntityEndPortal {

        @Override
        public boolean shouldRenderFace(EnumFacing direction){
            return true;
        }
    }
}

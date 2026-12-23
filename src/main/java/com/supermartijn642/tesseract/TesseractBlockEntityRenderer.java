package com.supermartijn642.tesseract;

import com.supermartijn642.core.gui.ScreenUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityEndPortalRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

    private static final ResourceLocation STATIC_TEXTURE = new ResourceLocation("tesseract", "textures/blocks/center.png");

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

        if(TesseractConfig.staticPortalTexture.get())
            renderStaticCube();
        else{
            // Use vanilla's renderer, since shader mods replace the end portal rendering in there
            this.portalRenderer.squaredDistance = entity.getPos().distanceSq(TileEntityRendererDispatcher.staticPlayerX, TileEntityRendererDispatcher.staticPlayerY, TileEntityRendererDispatcher.staticPlayerZ);
            this.portalRenderer.render(this.portalEntity, 0, 0, 0, partialTicks, combinedOverlay, alpha);
        }

        GlStateManager.popMatrix();
    }

    private static void renderStaticCube(){
        float lightmapX = OpenGlHelper.lastBrightnessX, lightmapY = OpenGlHelper.lastBrightnessY;
        GlStateManager.disableLighting();
        GlStateManager.color(1, 1, 1, 1);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        ScreenUtils.bindTexture(STATIC_TEXTURE);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder builder = tessellator.getBuffer();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        renderStaticFace(builder, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1);
        renderStaticFace(builder, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0, 0);
        renderStaticFace(builder, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0);
        renderStaticFace(builder, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0);
        renderStaticFace(builder, 0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1);
        renderStaticFace(builder, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0);
        tessellator.draw();

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightmapX, lightmapY);
        GlStateManager.enableLighting();
    }

    private static void renderStaticFace(BufferBuilder builder, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4){
        renderStaticVertex(builder, x1, y1, z1, 0, 1);
        renderStaticVertex(builder, x2, y2, z2, 1, 1);
        renderStaticVertex(builder, x3, y3, z3, 1, 0);
        renderStaticVertex(builder, x4, y4, z4, 0, 0);
    }

    private static void renderStaticVertex(BufferBuilder builder, float x, float y, float z, float u, float v){
        builder.pos(x, y, z).tex(u, v).endVertex();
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

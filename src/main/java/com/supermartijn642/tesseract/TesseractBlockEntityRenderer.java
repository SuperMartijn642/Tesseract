package com.supermartijn642.tesseract;

import com.mojang.blaze3d.vertex.PoseStack;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;

/**
 * Created 3/19/2020 by SuperMartijn642
 */
public class TesseractBlockEntityRenderer implements CustomBlockEntityRenderer<TesseractBlockEntity> {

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

        // Use vanilla's renderer, since shader mods replace the end portal rendering in there
        this.portalRenderer.render(this.portalEntity, partialTicks, poseStack, bufferSource, combinedLight, combinedOverlay, ClientUtils.getMinecraft().gameRenderer.getMainCamera().getPosition());

        poseStack.popPose();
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

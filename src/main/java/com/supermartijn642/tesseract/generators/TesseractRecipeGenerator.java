package com.supermartijn642.tesseract.generators;

import com.supermartijn642.core.generator.RecipeGenerator;
import com.supermartijn642.core.generator.ResourceCache;
import com.supermartijn642.tesseract.Tesseract;
import net.neoforged.neoforge.common.Tags;

/**
 * Created 23/12/2022 by SuperMartijn642
 */
public class TesseractRecipeGenerator extends RecipeGenerator {

    public TesseractRecipeGenerator(ResourceCache cache){
        super("tesseract", cache);
    }

    @Override
    public void generate(){
        // Tesseract recipe
        this.shaped(Tesseract.tesseract)
            .pattern("ABA")
            .pattern("BCB")
            .pattern("ABA")
            .input('A', Tags.BlockItems.OBSIDIANS.item())
            .input('B', Tags.Items.ENDER_PEARLS)
            .input('C', Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.item());
    }
}

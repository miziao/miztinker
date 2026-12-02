package com.mizi.miztinker.compat.jei;

import com.mizi.miztinker.miztinker;
import com.mizi.miztinker.recipes.RainbowSmelteryConversion;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

import java.util.List;

/** Loaded by JEI on the client; common mod initialization does not reference this class. */
@JeiPlugin
public final class MiztinkerJeiPlugin implements IModPlugin {
    public static final RecipeType<RainbowSmelteryConversion> RAINBOW_MIXING =
            RecipeType.create(miztinker.MODID, "rainbow_smeltery_mixing", RainbowSmelteryConversion.class);

    @Override
    public ResourceLocation getPluginUid() {
        return miztinker.location("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new RainbowSmelteryCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(RAINBOW_MIXING, List.of(RainbowSmelteryConversion.INSTANCE));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(TinkerSmeltery.smelteryController), RAINBOW_MIXING);
    }
}

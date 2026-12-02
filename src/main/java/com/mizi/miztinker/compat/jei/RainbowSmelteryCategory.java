package com.mizi.miztinker.compat.jei;

import com.mizi.miztinker.miztinker;
import com.mizi.miztinker.recipes.RainbowSmelteryConversion;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

/** JEI-only display for the smeltery's arbitrary-fluid conversion. */
public final class RainbowSmelteryCategory implements IRecipeCategory<RainbowSmelteryConversion> {
    private static final String TRANSLATION = "jei.miztinker.rainbow_mixing.";
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "textures/gui/jei/alloy.png");
    private static final int INPUT_X = 4;
    private static final int INPUT_Y = 16;
    private static final int COLUMNS = 5;
    private static final int SLOT_SIZE = 18;
    private static final int ROWS = (RainbowSmelteryConversion.REQUIRED_FLUID_TYPES + COLUMNS - 1) / COLUMNS;
    private static final int FOOTER_Y = INPUT_Y + ROWS * SLOT_SIZE + 6;

    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;
    private final IDrawable outputTank;

    public RainbowSmelteryCategory(IGuiHelper helper) {
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(TinkerSmeltery.smelteryController));
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(TEXTURE, 172, 0, 24, 17);
        outputTank = helper.createDrawable(TEXTURE, 121, 0, 48, 51);
    }

    @Override
    public RecipeType<RainbowSmelteryConversion> getRecipeType() {
        return MiztinkerJeiPlugin.RAINBOW_MIXING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(TRANSLATION + "title");
    }

    @Override
    public int getWidth() {
        return 172;
    }

    @Override
    public int getHeight() {
        return FOOTER_Y + 11;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RainbowSmelteryConversion recipe, IFocusGroup focuses) {
        // Only a real OUTPUT ingredient is needed for left-click recipe lookup.
        // Drawing wildcard inputs avoids inventing fixed fluids, amounts or fuel requirements.
        builder.addSlot(RecipeIngredientRole.OUTPUT, 136, 35)
                .setFluidRenderer(RainbowSmelteryConversion.OUTPUT_AMOUNT, false, 16, 32)
                .addIngredient(ForgeTypes.FLUID_STACK, recipe.getOutput());
    }

    @Override
    public void draw(RainbowSmelteryConversion recipe, IRecipeSlotsView slots, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable(TRANSLATION + "inputs",
                RainbowSmelteryConversion.REQUIRED_FLUID_TYPES), INPUT_X, 2, 0x404040, false);

        Component placeholder = Component.translatable(TRANSLATION + "placeholder");
        int placeholderWidth = font.width(placeholder);
        for (int i = 0; i < RainbowSmelteryConversion.REQUIRED_FLUID_TYPES; i++) {
            int x = INPUT_X + (i % COLUMNS) * SLOT_SIZE;
            int y = INPUT_Y + (i / COLUMNS) * SLOT_SIZE;
            slot.draw(graphics, x, y);
            graphics.drawString(font, placeholder, x + (SLOT_SIZE - placeholderWidth) / 2, y + 5, 0x555555, false);
        }

        arrow.draw(graphics, 98, 43);
        outputTank.draw(graphics, 120, 24);
        Component amount = Component.translatable(TRANSLATION + "amount", RainbowSmelteryConversion.OUTPUT_AMOUNT);
        graphics.drawString(font, amount, 144 - font.width(amount) / 2, 79, 0x404040, false);
        graphics.drawString(font, Component.translatable(TRANSLATION + "consumes_all"),
                INPUT_X, FOOTER_Y, 0x804040, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RainbowSmelteryConversion recipe,
                           IRecipeSlotsView slots, double mouseX, double mouseY) {
        boolean overInputs = mouseX >= INPUT_X && mouseX < INPUT_X + COLUMNS * SLOT_SIZE
                && mouseY >= 0 && mouseY < INPUT_Y + ROWS * SLOT_SIZE;
        boolean overWarning = mouseX >= 0 && mouseX < getWidth() && mouseY >= FOOTER_Y && mouseY < getHeight();
        if (overInputs || overWarning) {
            tooltip.add(Component.translatable(TRANSLATION + "any_fluid"));
            tooltip.add(Component.translatable(TRANSLATION + "distinct",
                    RainbowSmelteryConversion.REQUIRED_FLUID_TYPES).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(TRANSLATION + "no_fixed_amount").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(TRANSLATION + "consumes_all").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public ResourceLocation getRegistryName(RainbowSmelteryConversion recipe) {
        return miztinker.location("rainbow_smeltery_mixing");
    }
}

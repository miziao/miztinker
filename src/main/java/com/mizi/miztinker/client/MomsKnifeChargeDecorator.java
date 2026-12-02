package com.mizi.miztinker.client;

import com.mizi.miztinker.item.tool.moms_knife;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.IItemDecorator;

public class MomsKnifeChargeDecorator implements IItemDecorator {
    private static final int BAR_X = 2;
    private static final int BAR_Y = 10;
    private static final int BAR_WIDTH = 13;
    private static final int BAR_HEIGHT = 2;
    private static final int BACKGROUND_COLOR = 0xFF000000;
    private static final int CHARGE_COLOR = 0xFF20E020;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        float charge = moms_knife.getChargePercent(stack);
        if (charge <= 0.0F) {
            return false;
        }

        int fillWidth = Math.max(1, Math.round(BAR_WIDTH * charge));
        int x = xOffset + BAR_X;
        int y = yOffset + BAR_Y;
        guiGraphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, BACKGROUND_COLOR);
        guiGraphics.fill(x, y, x + fillWidth, y + BAR_HEIGHT, CHARGE_COLOR);
        return false;
    }
}

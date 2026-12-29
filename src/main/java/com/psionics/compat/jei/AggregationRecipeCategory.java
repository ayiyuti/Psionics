package com.psionics.compat.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 灵能聚合台配方类别：核心材料居中，台座材料围在四周（上/右/下/左），
 * 箭头指向产物——还原现实中台座环绕聚合台的摆放方式。
 * 顶部说明文字提示启动方式（灵能权杖右键或红石信号）。
 */
public class AggregationRecipeCategory implements IRecipeCategory<AggregationRecipeEntry> {

    public static final int WIDTH = 152;
    public static final int HEIGHT = 80;

    /** 环绕核心的台座材料槽位：上、右、下、左（最多 4 种） */
    private static final int[][] RING = {{58, 14}, {94, 36}, {58, 58}, {22, 36}};

    private final RecipeType<AggregationRecipeEntry> type;
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public AggregationRecipeCategory(RecipeType<AggregationRecipeEntry> type, IJeiHelpers helpers) {
        this.type = type;
        this.background = helpers.getGuiHelper().createBlankDrawable(WIDTH, HEIGHT);
        this.icon = helpers.getGuiHelper().createDrawableItemLike(
                com.psionics.GoldWorks.SPIRIT_AGGREGATION_TABLE.get());
        this.arrow = helpers.getGuiHelper().getRecipeArrow();
    }

    @Override
    public RecipeType<AggregationRecipeEntry> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return Component.literal("灵能聚合台");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(mezz.jei.api.gui.builder.IRecipeLayoutBuilder builder, AggregationRecipeEntry recipe,
                          mezz.jei.api.recipe.IFocusGroup focuses) {
        // 核心材料居中
        builder.addInputSlot(58, 36).addItemStack(recipe.inputs.get(0)).setStandardSlotBackground();
        // 台座材料环绕四周（同种已合并计数）
        for (int i = 0; i < RING.length && 1 + i < recipe.inputs.size(); i++) {
            builder.addInputSlot(RING[i][0], RING[i][1])
                    .addItemStack(recipe.inputs.get(1 + i)).setStandardSlotBackground();
        }
        // 产物在右侧
        builder.addOutputSlot(134, 36).addItemStack(recipe.output).setOutputSlotBackground();
    }

    @Override
    public void draw(AggregationRecipeEntry recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics,
                     double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        guiGraphics.drawString(font, recipe.note, 2, 2, 0xFF707070, false);
        arrow.draw(guiGraphics, 114, 38);
    }
}

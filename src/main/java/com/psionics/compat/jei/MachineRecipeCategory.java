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
import net.minecraft.world.level.ItemLike;

import java.util.List;

/**
 * 通用机器配方类别：上排显示说明文字（耗时/耗电/流体量），
 * 中排输入槽 → 箭头 → 输出槽。所有金币机器共用一套布局。
 */
public class MachineRecipeCategory implements IRecipeCategory<MachineRecipeEntry> {

    public static final int WIDTH = 104;
    public static final int HEIGHT = 42;

    private final RecipeType<MachineRecipeEntry> type;
    private final Component title;
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public MachineRecipeCategory(RecipeType<MachineRecipeEntry> type, Component title,
                                 ItemLike iconItem, IJeiHelpers helpers) {
        this.type = type;
        this.title = title;
        this.background = helpers.getGuiHelper().createBlankDrawable(WIDTH, HEIGHT);
        this.icon = helpers.getGuiHelper().createDrawableItemLike(iconItem);
        this.arrow = helpers.getGuiHelper().getRecipeArrow();
    }

    @Override
    public RecipeType<MachineRecipeEntry> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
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
    public void setRecipe(mezz.jei.api.gui.builder.IRecipeLayoutBuilder builder, MachineRecipeEntry recipe,
                          mezz.jei.api.recipe.IFocusGroup focuses) {
        // 输入槽：从左侧排开，最多 3 个
        int x = 2;
        List<ItemStack> inputs = recipe.inputs;
        for (int i = 0; i < inputs.size() && i < 3; i++) {
            builder.addInputSlot(x, 20).addItemStack(inputs.get(i)).setStandardSlotBackground();
            x += 18;
        }
        // 输出槽：固定右侧
        List<ItemStack> outputs = recipe.outputs;
        if (!outputs.isEmpty()) {
            builder.addOutputSlot(WIDTH - 20, 20).addItemStack(outputs.get(0)).setOutputSlotBackground();
        }
    }

    @Override
    public void draw(MachineRecipeEntry recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics,
                     double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        if (!recipe.note.isEmpty()) {
            guiGraphics.drawString(font, recipe.note, 2, 2, 0xFF707070, false);
        }
        arrow.draw(guiGraphics, WIDTH / 2 - 8, 22);
    }
}

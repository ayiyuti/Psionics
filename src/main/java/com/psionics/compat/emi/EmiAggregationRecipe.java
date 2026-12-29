package com.psionics.compat.emi;

import com.psionics.GoldWorks;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * EMI 灵能聚合台配方条目：核心 + 台座材料（同种合并计数）→ 产物。
 */
public class EmiAggregationRecipe implements EmiRecipe {

    private final ResourceLocation id;
    private final List<EmiIngredient> inputs;
    private final EmiStack output;

    public EmiAggregationRecipe(ResourceLocation id, List<EmiIngredient> inputs, EmiStack output) {
        this.id = id;
        this.inputs = inputs;
        this.output = output;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return GoldWorksEmiPlugin.AGGREGATION;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return List.of(output);
    }

    @Override
    public int getDisplayWidth() {
        return 152;
    }

    @Override
    public int getDisplayHeight() {
        return 80;
    }

    /** 环绕核心的台座材料槽位：上、右、下、左（最多 4 种） */
    private static final int[][] RING = {{58, 14}, {94, 36}, {58, 58}, {22, 36}};

    @Override
    public void addWidgets(WidgetHolder widgets) {
        // 说明文字：启动方式
        widgets.addText(Component.literal("灵能权杖右键或红石信号启动"),
                2, 2, 0xFF707070, false);
        // 核心材料居中
        widgets.addSlot(inputs.get(0), 58, 36);
        // 台座材料环绕四周
        for (int i = 0; i < RING.length && 1 + i < inputs.size(); i++) {
            widgets.addSlot(inputs.get(1 + i), RING[i][0], RING[i][1]);
        }
        widgets.addFillingArrow(114, 38, 0xFF808080);
        widgets.addSlot(output, 134, 36).recipeContext(this);
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public boolean hideCraftable() {
        return false;
    }

    @Override
    public net.minecraft.world.item.crafting.Recipe<?> getBackingRecipe() {
        return null;
    }
}

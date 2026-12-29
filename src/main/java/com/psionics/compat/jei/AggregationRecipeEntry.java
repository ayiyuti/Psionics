package com.psionics.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 灵能聚合台配方条目：核心 + 台座材料（同种合并计数）→ 产物。
 */
public class AggregationRecipeEntry {

    public final ResourceLocation id;
    /** 输入物品（含数量）：第 0 个是核心材料，其余为台座材料 */
    public final List<ItemStack> inputs;
    /** 产物（含数量） */
    public final ItemStack output;
    /** 说明：启动方式等 */
    public final String note;

    public AggregationRecipeEntry(ResourceLocation id, List<ItemStack> inputs, ItemStack output, String note) {
        this.id = id;
        this.inputs = inputs;
        this.output = output;
        this.note = note == null ? "" : note;
    }
}

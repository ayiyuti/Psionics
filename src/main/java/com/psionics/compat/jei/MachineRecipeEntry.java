package com.psionics.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 机器配方条目：把硬编码的机器逻辑包装成 JEI/EMI 可显示的"配方"。
 * inputs/outputs 用带数量的物品堆栈表示；流体输入输出用桶物品代替，
 * 具体毫升数写在 note 里。
 */
public class MachineRecipeEntry {

    public final ResourceLocation id;
    /** 输入物品（含数量），流体输入用桶代替 */
    public final List<ItemStack> inputs;
    /** 输出物品（含数量），流体输出用桶代替 */
    public final List<ItemStack> outputs;
    /** 额外说明：耗时、耗电、流体量等 */
    public final String note;

    public MachineRecipeEntry(ResourceLocation id, List<ItemStack> inputs, List<ItemStack> outputs, String note) {
        this.id = id;
        this.inputs = inputs;
        this.outputs = outputs;
        this.note = note == null ? "" : note;
    }
}

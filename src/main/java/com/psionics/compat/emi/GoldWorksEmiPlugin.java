package com.psionics.compat.emi;

import com.psionics.GoldWorks;
import com.psionics.spirit.AggregationRecipes;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * EMI 兼容插件：把灵能聚合台的硬编码配方包装成可查看的条目。
 * 注解 @EmiEntrypoint 由 EMI 扫描加载；未装 EMI 时本类不会被加载。
 */
@EmiEntrypoint
public class GoldWorksEmiPlugin implements EmiPlugin {

    public static final EmiRecipeCategory AGGREGATION = new EmiRecipeCategory(
            new ResourceLocation(GoldWorks.MODID, "aggregation"),
            EmiStack.of(GoldWorks.SPIRIT_AGGREGATION_TABLE.get()),
            EmiStack.of(GoldWorks.SPIRIT_AGGREGATION_TABLE.get()));

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(AGGREGATION);
        registry.addWorkstation(AGGREGATION, EmiStack.of(GoldWorks.SPIRIT_AGGREGATION_TABLE.get()));

        for (AggregationRecipes.Recipe r : AggregationRecipes.all()) {
            // 合并同种材料：核心 + 台座材料
            LinkedHashMap<Item, Integer> merged = new LinkedHashMap<>();
            merged.merge(r.core(), 1, Integer::sum);
            for (Item ing : r.ingredients()) merged.merge(ing, 1, Integer::sum);
            List<EmiStack> inputs = new ArrayList<>();
            for (var e : merged.entrySet()) inputs.add(EmiStack.of(new net.minecraft.world.item.ItemStack(e.getKey(), e.getValue())));
            String path = BuiltInRegistries.ITEM.getKey(r.result().getItem()).getPath();
            registry.addRecipe(new EmiAggregationRecipe(
                    new ResourceLocation(GoldWorks.MODID, "aggregation_" + path),
                    List.copyOf(inputs),
                    EmiStack.of(r.result())));
        }
    }
}

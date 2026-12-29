package com.psionics.compat.jei;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritCrusherBlockEntity;
import com.psionics.blockentity.SpiritRestorerBlockEntity;
import net.minecraft.network.chat.Component;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI 兼容插件：把各机器的硬编码配方包装成可查看的条目。
 * 金炉走原版熔炼配方，JEI 自动显示，无需注册。
 * 注解 @JeiPlugin 由 JEI 扫描加载；未装 JEI 时本类不会被加载。
 */
@JeiPlugin
public class GoldWorksJeiPlugin implements IModPlugin {

    private static final TagKey<Item> RAW_MATERIALS =
            TagKey.create(Registries.ITEM, new ResourceLocation("forge", "raw_materials"));
    private static final TagKey<Item> DUSTS =
            TagKey.create(Registries.ITEM, new ResourceLocation("forge", "dusts"));

    public static final RecipeType<MachineRecipeEntry> CRUSHER_BASIC =
            RecipeType.create(GoldWorks.MODID, "crusher_basic", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> CRUSHER_ADVANCED =
            RecipeType.create(GoldWorks.MODID, "crusher_advanced", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> CATALYZER =
            RecipeType.create(GoldWorks.MODID, "catalyzer", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> RESTORER =
            RecipeType.create(GoldWorks.MODID, "restorer", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> SOLIDIFIER =
            RecipeType.create(GoldWorks.MODID, "solidifier", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> MELTER =
            RecipeType.create(GoldWorks.MODID, "melter", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> MINT =
            RecipeType.create(GoldWorks.MODID, "mint", MachineRecipeEntry.class);
    public static final RecipeType<MachineRecipeEntry> GENERATOR =
            RecipeType.create(GoldWorks.MODID, "generator", MachineRecipeEntry.class);
    public static final RecipeType<AggregationRecipeEntry> AGGREGATION =
            RecipeType.create(GoldWorks.MODID, "aggregation", AggregationRecipeEntry.class);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(GoldWorks.MODID, path);
    }

    private static ItemStack stack(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers helpers = registration.getJeiHelpers();
        registration.addRecipeCategories(
                new MachineRecipeCategory(CRUSHER_BASIC, Component.literal("粉碎机（普通档）"),
                        GoldWorks.SPIRIT_CRUSHER.get(), helpers),
                new MachineRecipeCategory(CRUSHER_ADVANCED, Component.literal("高能粉碎机"),
                        GoldWorks.SPIRIT_CRUSHER_ADVANCED.get(), helpers),
                new MachineRecipeCategory(CATALYZER, Component.literal("灵能催化机"),
                        GoldWorks.SPIRIT_CATALYZER.get(), helpers),
                new MachineRecipeCategory(RESTORER, Component.literal("还原机"),
                        GoldWorks.SPIRIT_RESTORER.get(), helpers),
                new MachineRecipeCategory(SOLIDIFIER, Component.literal("固化机"),
                        GoldWorks.SPIRIT_SOLIDIFIER.get(), helpers),
                new MachineRecipeCategory(MELTER, Component.literal("硬币融化机"),
                        GoldWorks.GOLD_COIN_MELTER.get(), helpers),
                new MachineRecipeCategory(MINT, Component.literal("硬币铸造机"),
                        GoldWorks.GOLD_COIN_MINT.get(), helpers),
                new MachineRecipeCategory(GENERATOR, Component.literal("金币发电机"),
                        GoldWorks.GOLD_COIN_GENERATOR.get(), helpers),
                new AggregationRecipeCategory(AGGREGATION, helpers)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(CRUSHER_BASIC, crusherBasicRecipes());
        registration.addRecipes(CRUSHER_ADVANCED, crusherAdvancedRecipes());
        registration.addRecipes(CATALYZER, List.of(
                new MachineRecipeEntry(id("catalyzer"),
                        List.of(stack(GoldWorks.RAW_SPIRIT_GOLD.get(), 2),
                                stack(GoldWorks.SPIRIT_CATALYST.get(), 1)),
                        List.of(stack(GoldWorks.PURIFIED_SPIRIT_GOLD.get(), 2)),
                        "灵能催化机 · 消耗催化剂")
        ));
        registration.addRecipes(RESTORER, restorerRecipes());
        registration.addRecipes(SOLIDIFIER, List.of(
                new MachineRecipeEntry(id("solidifier"),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1)),
                        List.of(stack(GoldWorks.SPIRIT_CATALYST.get(), 5)),
                        "1000 mB 熔融钱币 · 200 tick · 4000 FE")));
        registration.addRecipes(MELTER, List.of(
                new MachineRecipeEntry(id("melter_coin"),
                        List.of(stack(GoldWorks.GOLD_COIN.get(), 1)),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1)),
                        "融出 1000 mB 熔融钱币 · 100 tick · 2000 FE"),
                new MachineRecipeEntry(id("melter_raw"),
                        List.of(stack(GoldWorks.RAW_SPIRIT_GOLD.get(), 1)),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1)),
                        "融出 500 mB 熔融钱币 · 100 tick · 2000 FE"),
                new MachineRecipeEntry(id("melter_ingot"),
                        List.of(stack(GoldWorks.SPIRIT_GOLD_INGOT.get(), 1)),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1)),
                        "融出 1000 mB 熔融钱币 · 100 tick · 2000 FE")));
        registration.addRecipes(MINT, List.of(
                new MachineRecipeEntry(id("mint_coin"),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1),
                                stack(GoldWorks.COIN_MOLD.get(), 1)),
                        List.of(stack(GoldWorks.GOLD_COIN.get(), 1)),
                        "1000 mB 熔融钱币 · 100 tick · 2000 FE"),
                new MachineRecipeEntry(id("mint_ingot"),
                        List.of(stack(GoldWorks.MOLTEN_COIN_BUCKET.get(), 1),
                                stack(GoldWorks.INGOT_MOLD.get(), 1)),
                        List.of(stack(GoldWorks.SPIRIT_GOLD_INGOT.get(), 1)),
                        "1000 mB 熔融钱币 · 100 tick · 2000 FE")));
        registration.addRecipes(GENERATOR, List.of(
                new MachineRecipeEntry(id("generator_coin"),
                        List.of(stack(GoldWorks.GOLD_COIN.get(), 1)),
                        List.of(),
                        "每枚燃烧 100 tick，发电 2000 FE（面值越高发越多）")));
        registration.addRecipes(AGGREGATION, aggregationRecipes());
    }

    /** 灵能聚合台：核心 + 台座材料（同种合并计数）→ 产物 */
    private static List<AggregationRecipeEntry> aggregationRecipes() {
        List<AggregationRecipeEntry> list = new ArrayList<>();
        for (com.psionics.spirit.AggregationRecipes.Recipe r : com.psionics.spirit.AggregationRecipes.all()) {
            // 合并同种材料：核心 + 台座材料
            java.util.LinkedHashMap<Item, Integer> merged = new java.util.LinkedHashMap<>();
            merged.merge(r.core(), 1, Integer::sum);
            for (Item ing : r.ingredients()) merged.merge(ing, 1, Integer::sum);
            List<ItemStack> inputs = new ArrayList<>();
            for (var e : merged.entrySet()) inputs.add(new ItemStack(e.getKey(), e.getValue()));
            String path = BuiltInRegistries.ITEM.getKey(r.result().getItem()).getPath();
            list.add(new AggregationRecipeEntry(id("aggregation_" + path),
                    inputs, r.result(), "灵能权杖右键或红石信号启动"));
        }
        return list;
    }

    /** 普通粉碎机：粗矿 → 对应矿物粉（兼容所有模组粗矿） */
    private static List<MachineRecipeEntry> crusherBasicRecipes() {
        List<MachineRecipeEntry> list = new ArrayList<>();
        list.add(new MachineRecipeEntry(id("crusher_basic_spirit"),
                List.of(stack(GoldWorks.RAW_SPIRIT_GOLD.get(), 1)),
                List.of(stack(GoldWorks.SPIRIT_DUST.get(), 1)),
                "1 粗矿 → 1 粉 · 200 tick · 2000 FE"));
        BuiltInRegistries.ITEM.getTagOrEmpty(RAW_MATERIALS).forEach(holder -> {
            ItemStack in = new ItemStack(holder.value());
            SpiritCrusherBlockEntity.resolveDust(in).ifPresent(dust ->
                    list.add(new MachineRecipeEntry(
                            id("crusher_basic_" + BuiltInRegistries.ITEM.getKey(holder.value()).getPath()),
                            List.of(new ItemStack(holder.value(), 1)),
                            List.of(new ItemStack(dust, 1)),
                            "1 粗矿 → 1 粉 · 200 tick · 2000 FE")));
        });
        return list;
    }

    /** 高能粉碎机：粗矿 x2 → 灵能粉 x5 */
    private static List<MachineRecipeEntry> crusherAdvancedRecipes() {
        List<MachineRecipeEntry> list = new ArrayList<>();
        list.add(new MachineRecipeEntry(id("crusher_advanced_spirit"),
                List.of(stack(GoldWorks.RAW_SPIRIT_GOLD.get(), 2)),
                List.of(stack(GoldWorks.SPIRIT_DUST.get(), 5)),
                "2 粗矿 → 5 灵能粉 · 400 tick · 12000 FE"));
        BuiltInRegistries.ITEM.getTagOrEmpty(RAW_MATERIALS).forEach(holder -> {
            ItemStack in = new ItemStack(holder.value());
            SpiritCrusherBlockEntity.resolveDust(in).ifPresent(dust ->
                    list.add(new MachineRecipeEntry(
                            id("crusher_advanced_" + BuiltInRegistries.ITEM.getKey(holder.value()).getPath()),
                            List.of(new ItemStack(holder.value(), 2)),
                            List.of(new ItemStack(dust, 5)),
                            "2 粗矿 → 5 灵能粉 · 400 tick · 12000 FE")));
        });
        return list;
    }

    /** 还原机：矿物粉 → 对应粗矿（兼容所有模组粉末） */
    private static List<MachineRecipeEntry> restorerRecipes() {
        List<MachineRecipeEntry> list = new ArrayList<>();
        list.add(new MachineRecipeEntry(id("restorer_spirit"),
                List.of(stack(GoldWorks.SPIRIT_DUST.get(), 2)),
                List.of(stack(GoldWorks.RAW_SPIRIT_GOLD.get(), 1)),
                "2 灵能粉 → 1 灵能金原石 · 200 tick"));
        BuiltInRegistries.ITEM.getTagOrEmpty(DUSTS).forEach(holder -> {
            ItemStack in = new ItemStack(holder.value());
            SpiritRestorerBlockEntity.resolveRaw(in).ifPresent(raw ->
                    list.add(new MachineRecipeEntry(
                            id("restorer_" + BuiltInRegistries.ITEM.getKey(holder.value()).getPath()),
                            List.of(new ItemStack(holder.value(), 2)),
                            List.of(new ItemStack(raw, 1)),
                            "2 粉 → 1 粗矿 · 200 tick")));
        });
        return list;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(CRUSHER_BASIC, GoldWorks.SPIRIT_CRUSHER.get());
        registration.addRecipeCatalysts(CRUSHER_ADVANCED, GoldWorks.SPIRIT_CRUSHER_ADVANCED.get());
        registration.addRecipeCatalysts(CATALYZER, GoldWorks.SPIRIT_CATALYZER.get());
        registration.addRecipeCatalysts(RESTORER, GoldWorks.SPIRIT_RESTORER.get());
        registration.addRecipeCatalysts(SOLIDIFIER, GoldWorks.SPIRIT_SOLIDIFIER.get());
        registration.addRecipeCatalysts(MELTER, GoldWorks.GOLD_COIN_MELTER.get());
        registration.addRecipeCatalysts(MINT, GoldWorks.GOLD_COIN_MINT.get());
        registration.addRecipeCatalysts(GENERATOR, GoldWorks.GOLD_COIN_GENERATOR.get());
        registration.addRecipeCatalysts(AGGREGATION, GoldWorks.SPIRIT_AGGREGATION_TABLE.get());
    }
}

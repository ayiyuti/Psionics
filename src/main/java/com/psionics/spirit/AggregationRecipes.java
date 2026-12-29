package com.psionics.spirit;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 灵能聚合台配方：核心材料放在聚合台上，其余材料摆在附近灵能台座顶面。
 * 聚合台自动扫描周围台座，材料配齐就开始聚合，完成后核心材料变成产物。
 *
 * 配方为代码注册（与粉碎机等机器配方风格一致）。
 */
public class AggregationRecipes {

    /** 一条聚合配方：核心 + 台座材料（每种一个台座）+ 产物 */
    public record Recipe(Item core, List<Item> ingredients, ItemStack result) {}

    private static final List<Recipe> RECIPES = new ArrayList<>();

    static {
        // 灵能石板 ×2：平滑石为核心，两个台座供灵能粉
        RECIPES.add(new Recipe(net.minecraft.world.level.block.Blocks.SMOOTH_STONE.asItem(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_SLATE(), 2)));
        // 灵能台座：平滑石为核心，台座供灵能金锭 + 灵能粉
        RECIPES.add(new Recipe(net.minecraft.world.level.block.Blocks.SMOOTH_STONE.asItem(),
                List.of(GoldItems.SPIRIT_GOLD_INGOT(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_PEDESTAL(), 1)));
        // 灵能权杖：灵能金锭为核心，台座供木棍 + 灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.STICK(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_WAND(), 1)));
        // 灵能透镜：灵能金锭为核心，台座供玻璃板 + 两个灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.GLASS_PANE(), GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_LENS(), 1)));
        // 灵能吊坠：灵能金锭为核心，台座供灵能金原石 + 金币 + 灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.RAW_SPIRIT_GOLD(), GoldItems.GOLD_COIN(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_PENDANT(), 1)));
        // —— 魔法线扩展配方 ——
        // 灵能催化剂 ×2：灵能金锭为核心，台座供三份灵能粉（聚合台批量做催化剂）
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_CATALYST(), 2)));
        // 纯净灵能金原石 ×2：灵能金原石为核心，台座供灵能粉 + 催化剂（跳过催化机的聚合路线）
        RECIPES.add(new Recipe(GoldItems.RAW_SPIRIT_GOLD(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_CATALYST()),
                new ItemStack(GoldItems.PURIFIED_SPIRIT_GOLD(), 2)));
        // 灵脉探测器：灵能透镜为核心，台座供灵能金锭 + 灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_LENS(),
                List.of(GoldItems.SPIRIT_GOLD_INGOT(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_DETECTOR(), 1)));
        // 灵能高度调整器：灵能金锭为核心，台座供木棍 + 金币 + 灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.STICK(), GoldItems.GOLD_COIN(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_HEIGHT_ADJUSTER(), 1)));
        // 灵能扩散核心：灵能石板为核心，台座供灵能金锭 + 两份灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_SLATE(),
                List.of(GoldItems.SPIRIT_GOLD_INGOT(), GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_DIFFUSER(), 1)));
        // 财神符：灵能吊坠为核心，台座供两枚金币 + 两份灵能粉（魔法侧饰品）
        RECIPES.add(new Recipe(GoldItems.SPIRIT_PENDANT(),
                List.of(GoldItems.GOLD_COIN(), GoldItems.GOLD_COIN(),
                        GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.FORTUNE_TALISMAN(), 1)));
        // —— 灵能枪与术式核心 ——
        // 灵能枪：灵能金锭为核心，台座供灵能透镜 + 金币 + 两份灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.SPIRIT_LENS(), GoldItems.GOLD_COIN(),
                        GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPIRIT_GUN(), 1)));
        // 灵能弹核心：灵能透镜为核心，台座供两份灵能粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_LENS(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST()),
                new ItemStack(GoldItems.SPELL_CORE_BOLT(), 1)));
        // 灼烧弹核心：灵能透镜为核心，台座供灵能粉 + 烈焰粉
        RECIPES.add(new Recipe(GoldItems.SPIRIT_LENS(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.BLAZE_POWDER()),
                new ItemStack(GoldItems.SPELL_CORE_BURN(), 1)));
        // 治愈弹核心：灵能透镜为核心，台座供灵能粉 + 苹果
        RECIPES.add(new Recipe(GoldItems.SPIRIT_LENS(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.APPLE()),
                new ItemStack(GoldItems.SPELL_CORE_HEAL(), 1)));
        // 跃迁弹核心：灵能透镜为核心，台座供灵能粉 + 末影珍珠
        RECIPES.add(new Recipe(GoldItems.SPIRIT_LENS(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.ENDER_PEARL()),
                new ItemStack(GoldItems.SPELL_CORE_BLINK(), 1)));
        // —— 灵能框架 ——
        // 生灵框架：灵能金锭为核心，台座供两份灵能粉 + 两块生灵木木板
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST(),
                        GoldItems.SPIRIT_PLANKS(), GoldItems.SPIRIT_PLANKS()),
                new ItemStack(GoldItems.SPIRIT_FRAME(), 1)));
        // 血灵框架：灵能金锭为核心，台座供两份灵能粉 + 两块血灵木木板
        RECIPES.add(new Recipe(GoldItems.SPIRIT_GOLD_INGOT(),
                List.of(GoldItems.SPIRIT_DUST(), GoldItems.SPIRIT_DUST(),
                        GoldItems.BLOOD_PLANKS(), GoldItems.BLOOD_PLANKS()),
                new ItemStack(GoldItems.BLOOD_FRAME(), 1)));
        // 交界之星：下界之星为核心，台座供生灵之心 + 血灵之心
        RECIPES.add(new Recipe(net.minecraft.world.item.Items.NETHER_STAR,
                List.of(GoldItems.SPIRIT_HEART(), GoldItems.BLOOD_HEART()),
                new ItemStack(GoldItems.BOUNDARY_STAR(), 1)));
    }

    public static List<Recipe> all() {
        return RECIPES;
    }

    /** 找出以 core 为核心材料的所有配方 */
    public static List<Recipe> byCore(Item core) {
        List<Recipe> out = new ArrayList<>();
        for (Recipe r : RECIPES) {
            if (r.core() == core) out.add(r);
        }
        return out;
    }

    /**
     * 尝试匹配：core 为台上的核心材料，available 为附近台座上的物品
     * （每种物品的可用个数）。返回配齐的配方，没配齐返回 null。
     */
    public static Recipe match(Item core, java.util.Map<Item, Integer> available) {
        for (Recipe r : RECIPES) {
            if (r.core() != core) continue;
            // 每种材料需要的个数（同种材料可由多个台座提供）
            java.util.Map<Item, Integer> need = new java.util.HashMap<>();
            for (Item ing : r.ingredients()) need.merge(ing, 1, Integer::sum);
            boolean ok = true;
            for (var e : need.entrySet()) {
                if (available.getOrDefault(e.getKey(), 0) < e.getValue()) { ok = false; break; }
            }
            if (ok) return r;
        }
        return null;
    }

    /** 仅注册表引用（避免循环初始化问题，延迟到调用时取 RegistryObject） */
    private static class GoldItems {
        static Item SPIRIT_DUST() { return com.psionics.GoldWorks.SPIRIT_DUST.get(); }
        static Item SPIRIT_SLATE() { return com.psionics.GoldWorks.SPIRIT_SLATE.get(); }
        static Item SPIRIT_GOLD_INGOT() { return com.psionics.GoldWorks.SPIRIT_GOLD_INGOT.get(); }
        static Item SPIRIT_PEDESTAL() { return com.psionics.GoldWorks.SPIRIT_PEDESTAL.get().asItem(); }
        static Item SPIRIT_WAND() { return com.psionics.GoldWorks.SPIRIT_WAND.get(); }
        static Item SPIRIT_LENS() { return com.psionics.GoldWorks.SPIRIT_LENS.get(); }
        static Item SPIRIT_PENDANT() { return com.psionics.GoldWorks.SPIRIT_PENDANT.get(); }
        static Item RAW_SPIRIT_GOLD() { return com.psionics.GoldWorks.RAW_SPIRIT_GOLD.get(); }
        static Item GOLD_COIN() { return com.psionics.GoldWorks.GOLD_COIN.get(); }
        static Item STICK() { return net.minecraft.world.item.Items.STICK; }
        static Item GLASS_PANE() { return net.minecraft.world.level.block.Blocks.GLASS_PANE.asItem(); }
        static Item SPIRIT_CATALYST() { return com.psionics.GoldWorks.SPIRIT_CATALYST.get(); }
        static Item PURIFIED_SPIRIT_GOLD() { return com.psionics.GoldWorks.PURIFIED_SPIRIT_GOLD.get(); }
        static Item SPIRIT_DETECTOR() { return com.psionics.GoldWorks.SPIRIT_DETECTOR.get(); }
        static Item SPIRIT_HEIGHT_ADJUSTER() { return com.psionics.GoldWorks.SPIRIT_HEIGHT_ADJUSTER.get(); }
        static Item SPIRIT_DIFFUSER() { return com.psionics.GoldWorks.SPIRIT_DIFFUSER_ITEM.get(); }
        static Item FORTUNE_TALISMAN() { return com.psionics.GoldWorks.FORTUNE_TALISMAN.get(); }
        static Item SPIRIT_GUN() { return com.psionics.GoldWorks.SPIRIT_GUN.get(); }
        static Item SPELL_CORE_BOLT() { return com.psionics.GoldWorks.SPELL_CORE_BOLT.get(); }
        static Item SPELL_CORE_BURN() { return com.psionics.GoldWorks.SPELL_CORE_BURN.get(); }
        static Item SPELL_CORE_HEAL() { return com.psionics.GoldWorks.SPELL_CORE_HEAL.get(); }
        static Item SPELL_CORE_BLINK() { return com.psionics.GoldWorks.SPELL_CORE_BLINK.get(); }
        static Item BLAZE_POWDER() { return net.minecraft.world.item.Items.BLAZE_POWDER; }
        static Item APPLE() { return net.minecraft.world.item.Items.APPLE; }
        static Item ENDER_PEARL() { return net.minecraft.world.item.Items.ENDER_PEARL; }
        static Item SPIRIT_PLANKS() { return com.psionics.GoldWorks.SPIRIT_PLANKS.get().asItem(); }
        static Item BLOOD_PLANKS() { return com.psionics.GoldWorks.BLOOD_PLANKS.get().asItem(); }
        static Item SPIRIT_FRAME() { return com.psionics.GoldWorks.SPIRIT_FRAME.get().asItem(); }
        static Item BLOOD_FRAME() { return com.psionics.GoldWorks.BLOOD_FRAME.get().asItem(); }
        static Item SPIRIT_HEART() { return com.psionics.GoldWorks.SPIRIT_HEART.get(); }
        static Item BLOOD_HEART() { return com.psionics.GoldWorks.BLOOD_HEART.get(); }
        static Item BOUNDARY_STAR() { return com.psionics.GoldWorks.BOUNDARY_STAR.get(); }
    }
}

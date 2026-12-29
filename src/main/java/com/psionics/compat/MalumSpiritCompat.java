package com.psionics.compat;

import net.minecraft.world.item.ItemStack;

/**
 * 灵灾（Malum）精魄软兼容：不引入编译依赖，没装灵灾时判断一律为否。
 * Malum 的精魄是 malum 命名空间下以 _spirit 结尾的物品
 * （sacred_spirit / wicked_spirit / arcane_spirit / elemental_spirit / eldritch_spirit 等），
 * 部分版本还提供 malum:spirits 物品标签。两种特征命中其一即认为是精魄。
 * 复制阵放入 Malum 精魄后按原样复制（保留物品与全部 NBT）。
 */
public class MalumSpiritCompat {

    private static Boolean loaded = null;

    private MalumSpiritCompat() {}

    /** 灵灾（Malum）是否已安装 */
    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = net.minecraftforge.fml.ModList.get().isLoaded("malum");
        }
        return loaded;
    }

    /** 物品是不是灵灾（Malum）的精魄 */
    public static boolean isSpirit(ItemStack stack) {
        if (!isLoaded() || stack == null || stack.isEmpty()) return false;
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key != null && "malum".equals(key.getNamespace()) && key.getPath().endsWith("_spirit")) {
            return true;
        }
        // 兜底：命中 Malum 自己的 spirits 标签也算（标签不存在时安全返回 false）
        return stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                new net.minecraft.resources.ResourceLocation("malum", "spirits")));
    }
}

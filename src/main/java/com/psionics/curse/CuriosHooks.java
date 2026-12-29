package com.psionics.curse;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.function.Predicate;

/**
 * Curios 查询钩子：只在 Curios 已加载时被 CurseHelper 触碰。
 * 只查饰品栏装备位，不再扫描背包。
 */
final class CuriosHooks {
    private CuriosHooks() {}

    static boolean hasEquipped(Player player, Item item) {
        if (player == null || item == null) return false;
        Predicate<net.minecraft.world.item.ItemStack> filter = stack -> stack.is(item);
        return CuriosApi.getCuriosHelper()
                .findEquippedCurio(filter, player)
                .isPresent();
    }
}

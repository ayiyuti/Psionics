package com.psionics.jade;

import com.psionics.blockentity.SpiritPedestalBlockEntity;
import com.psionics.compat.GoetySoulCompat;
import com.psionics.item.CreativeSpiritSlateItem;
import com.psionics.item.SpiritGunItem;
import com.psionics.item.SpiritSlateItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 台座展示物的能量信息读取（Jade 悬浮提示用）。
 * 依次识别：诡厄巫法图腾（灵魂能量）、本模组灵能石板/术士发射器（灵能）、
 * 植物魔法魔力石板（魔力）、通用 FE 电池（Forge 能量能力）。
 * 都不匹配返回 null，悬浮提示只显示物品名。
 */
public final class ItemEnergyInfo {

    private ItemEnergyInfo() {}

    /** 返回能量描述（如 "灵能 3200/10000"），无能量信息返回 null */
    public static String describe(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        // 诡厄巫法图腾：灵魂能量
        if (GoetySoulCompat.isTotem(stack)) {
            return "灵魂 " + GoetySoulCompat.getSouls(stack) + "/" + GoetySoulCompat.getMaxSouls(stack);
        }

        // 本模组：灵能石板（含创造石板）
        if (stack.getItem() instanceof SpiritSlateItem) {
            if (stack.getItem() instanceof CreativeSpiritSlateItem) return "灵能 无限";
            return "灵能 " + SpiritSlateItem.getCharge(stack)
                    + "/" + SpiritPedestalBlockEntity.SLATE_CAPACITY;
        }

        // 本模组：术士发射器（武器，含创造版）
        if (stack.getItem() instanceof SpiritGunItem gun) {
            if (gun.hasInfiniteEnergy(stack)) return "灵能 无限";
            return "灵能 " + SpiritGunItem.getEnergy(stack) + "/" + SpiritGunItem.maxEnergy(stack);
        }

        // 植物魔法：魔力石板（NBT "mana"，上限 500000，创造标签无限）
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id != null && "botania".equals(id.getNamespace()) && "mana_tablet".equals(id.getPath())) {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.getBoolean("creative")) return "魔力 无限";
            int mana = tag == null ? 0 : tag.getInt("mana");
            return "魔力 " + mana + "/500000";
        }

        // 通用 FE 电池：Forge 能量能力
        var cap = stack.getCapability(ForgeCapabilities.ENERGY);
        if (cap.isPresent()) {
            var energy = cap.orElse(null);
            if (energy != null && energy.getMaxEnergyStored() > 0) {
                return "能量 " + energy.getEnergyStored() + "/" + energy.getMaxEnergyStored() + " FE";
            }
        }

        return null;
    }
}

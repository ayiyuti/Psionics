package com.psionics.spirit;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.List;

/**
 * 血的诅咒：使用血灵能后缠上玩家。
 * - 诅咒期间无法使用普通灵能（见 SpiritGunItem.drawEnergyFromSlates 的拦截）
 * - 所有中立生物直接敌对（见 BloodCurseHandler）
 * - 负面效果时长翻倍、火焰灼烧时间翻倍（见 BloodCurseHandler）
 * - 喝牛奶无法解除（治愈物品列表为空）
 */
public class BloodCurseEffect extends MobEffect {

    public BloodCurseEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B0000);
    }

    @Override
    public boolean isBeneficial() {
        return false;
    }

    /** 喝牛奶解不掉：不给任何治愈物品 */
    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }
}

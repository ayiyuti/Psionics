package com.psionics.blockentity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * 中继器统一接口：发射器与中继器的光束命中"会续射的方块实体"时，
 * 只认这个接口，不关心是单相还是多相中继器。
 */
public interface RelayBeamCarrier {

    /**
     * 续射：从本中继器朝目标（绑定目标或朝向）继续落术式效果。
     *
     * @param round 发射器里的术式弹
     * @param rgb   光束颜色（跟发射器染色走）
     * @param depth 当前链式深度（发射器直接命中为 0）
     */
    void continueBeam(ServerLevel serverLevel, ItemStack round, int rgb, int depth);
}

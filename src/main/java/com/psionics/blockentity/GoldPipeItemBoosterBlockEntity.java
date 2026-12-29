package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 物品增压泵：搬运速度是普通物品管道的 4 倍，缓冲也更大。
 */
public class GoldPipeItemBoosterBlockEntity extends GoldItemPipeBlockEntity {

    public static final int BOOST_TRANSFERS = 4;

    public GoldPipeItemBoosterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.ITEM_BOOSTER_BE.get(), pos, state);
    }

    @Override
    protected int transfersPerTick() {
        return BOOST_TRANSFERS;
    }

    @Override
    protected int slotCount() {
        return 8;
    }
}

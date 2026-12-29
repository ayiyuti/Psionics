package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 管道增压泵：搬运速度是普通管道的 4 倍，缓冲也更大。
 */
public class GoldPipeBoosterBlockEntity extends GoldFluidPipeBlockEntity {

    public static final int BOOST_RATE = RATE * 4;

    public GoldPipeBoosterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.BOOSTER_BE.get(), pos, state);
    }

    @Override
    protected int rate() {
        return BOOST_RATE;
    }

    @Override
    protected int bufferSize() {
        return 2000;
    }
}

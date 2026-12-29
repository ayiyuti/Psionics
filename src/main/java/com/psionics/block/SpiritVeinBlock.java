package com.psionics.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * 灵脉：自然生成在深板岩层的灵能金矿脉。
 * abundance：0=贫瘠 1=普通 2=充盈，挖掘掉落的原石数量随丰度增加。
 * 世界生成时按深度分布：越深越容易出充盈灵脉。
 */
public class SpiritVeinBlock extends Block {
    public static final IntegerProperty ABUNDANCE = IntegerProperty.create("abundance", 0, 2);

    public SpiritVeinBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ABUNDANCE, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ABUNDANCE);
    }
}

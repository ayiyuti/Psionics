package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 高级术式发射器：术式发射器的升级版，内置灵能上限 30000（基础版 3000 的 10 倍），
 * 其余机制（单弹槽、红石触发、增幅水晶、权杖瞄准、绑定）与基础版完全一致。
 */
public class AdvancedSpellEmitterBlockEntity extends SpellEmitterBlockEntity {

    /** 高级版内置灵能上限：基础版 3000 的 10 倍，9600 耗能的术式也能存下 */
    public static final int CAPACITY = 30000;

    public AdvancedSpellEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPELL_EMITTER_ADVANCED_BE.get(), pos, state);
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }
}

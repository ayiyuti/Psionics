package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/**
 * 管道开关阀：右键切换开/关；有红石信号时强制关闭。
 * 关闭时整段不搬运，对外也不通。
 */
public class GoldPipeValveBlockEntity extends GoldFluidPipeBlockEntity {

    public GoldPipeValveBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.VALVE_BE.get(), pos, state);
    }

    @Override
    protected boolean transferEnabled() {
        BlockState s = getBlockState();
        // 红石信号强制关闭，手动开关看 OPEN
        if (level != null && level.hasNeighborSignal(worldPosition)) return false;
        return s.getBlock() instanceof com.psionics.block.GoldPipeValveBlock v && s.getValue(v.OPEN());
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER && !transferEnabled()) {
            return LazyOptional.empty().cast();
        }
        return super.getCapability(cap, side);
    }
}

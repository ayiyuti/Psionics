package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;

/**
 * 管道过滤阀：只放行设定的液体（拿桶右键设定，空桶清除），未设定时全部放行。
 */
public class GoldPipeFilterBlockEntity extends GoldFluidPipeBlockEntity {

    /** 过滤的液体注册名，空串 = 不过滤 */
    private String filterFluid = "";

    public GoldPipeFilterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.FILTER_BE.get(), pos, state);
    }

    @Override
    protected boolean allowFluid(FluidStack stack) {
        if (filterFluid.isEmpty()) return true;
        var key = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(stack.getFluid());
        return key != null && key.toString().equals(filterFluid);
    }

    public void setFilter(String fluidId) {
        this.filterFluid = fluidId == null ? "" : fluidId;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public String getFilter() {
        return filterFluid;
    }

    /** 当前过滤的液体显示名，未设定返回 null */
    public Component filterName() {
        if (filterFluid.isEmpty()) return null;
        var fluid = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(
                new net.minecraft.resources.ResourceLocation(filterFluid));
        if (fluid == null) return null;
        return fluid.getFluidType().getDescription();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("FilterFluid", filterFluid);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        filterFluid = tag.contains("FilterFluid") ? tag.getString("FilterFluid") : "";
    }
}

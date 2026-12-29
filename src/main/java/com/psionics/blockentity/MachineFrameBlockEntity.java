package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/**
 * 多方块基座的方块实体：基座被核心隐藏后（HIDDEN=true）充当能力代理——
 * 扫上方 3x3 找任意带能量的方块实体，把它的能量能力转发给接到基座上的电缆。
 * 拐角基座额外带一个升级插孔：可插入一个升级模块（物品），采集井核心读取加成。
 */
public class MachineFrameBlockEntity extends BlockEntity {

    private ItemStack module = ItemStack.EMPTY; // 插入的升级模块

    public MachineFrameBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.MACHINE_FRAME_BE.get(), pos, state);
    }

    public ItemStack getModule() { return module; }

    /** 插入升级模块（调用方保证为空），并同步方块状态用于渲染插孔彩芯 */
    public void setModule(ItemStack stack) {
        module = stack.copy();
        setChanged();
        if (level != null && !level.isClientSide) {
            level.setBlock(worldPosition, getBlockState()
                    .setValue(com.psionics.block.MachineFrameBlock.MODULE, moduleIndexOf(stack)), 3);
        }
    }

    /** 取出模块并清空插孔状态 */
    public ItemStack takeModule() {
        ItemStack out = module;
        module = ItemStack.EMPTY;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.setBlock(worldPosition, getBlockState()
                    .setValue(com.psionics.block.MachineFrameBlock.MODULE, 0), 3);
        }
        return out;
    }

    /** 模块物品 → 方块状态索引（1速度 2聚能 3时运 4精准，0无） */
    public static int moduleIndexOf(ItemStack stack) {
        if (stack.is(GoldWorks.SPEED_MODULE.get())) return 1;
        if (stack.is(GoldWorks.ENERGY_MODULE.get())) return 2;
        if (stack.is(GoldWorks.FORTUNE_MODULE.get())) return 3;
        if (stack.is(GoldWorks.SILK_MODULE.get())) return 4;
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!module.isEmpty()) {
            tag.put("Module", module.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        module = tag.contains("Module") ? ItemStack.of(tag.getCompound("Module")) : ItemStack.EMPTY;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY && level != null
                && getBlockState().getValue(com.psionics.block.MachineFrameBlock.HIDDEN)) {
            // 扫上方 3x3，找任意暴露能量能力的方块实体
            BlockPos above = worldPosition.above();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockEntity be = level.getBlockEntity(above.offset(dx, 0, dz));
                    if (be != null) {
                        LazyOptional<T> lo = be.getCapability(cap, side);
                        if (lo.isPresent()) return lo;
                    }
                }
            }
        }
        return super.getCapability(cap, side);
    }
}

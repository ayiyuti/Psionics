package com.psionics.util;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/**
 * 按扳手模式包装接口：只进不出 / 只出不进。
 */
public final class FilterHandlers {
    private FilterHandlers() {}

    /** 物品：只许塞入 */
    public static IItemHandler insertOnly(IItemHandler inner) {
        return new IItemHandler() {
            @Override public int getSlots() { return inner.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return inner.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return inner.insertItem(slot, stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return inner.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return inner.isItemValid(slot, stack); }
        };
    }

    /** 物品：只许取出 */
    public static IItemHandler extractOnly(IItemHandler inner) {
        return new IItemHandler() {
            @Override public int getSlots() { return inner.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return inner.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return inner.extractItem(slot, amount, simulate); }
            @Override public int getSlotLimit(int slot) { return inner.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
        };
    }

    /** 流体：只许注入 */
    public static IFluidHandler fillOnly(IFluidHandler inner) {
        return new IFluidHandler() {
            @Override public int getTanks() { return inner.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { return inner.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return inner.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return inner.isFluidValid(tank, stack); }
            @Override public int fill(FluidStack resource, IFluidHandler.FluidAction action) { return inner.fill(resource, action); }
            @Override public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
            @Override public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) { return FluidStack.EMPTY; }
        };
    }

    /** 流体：只许抽取 */
    public static IFluidHandler drainOnly(IFluidHandler inner) {
        return new IFluidHandler() {
            @Override public int getTanks() { return inner.getTanks(); }
            @Override public FluidStack getFluidInTank(int tank) { return inner.getFluidInTank(tank); }
            @Override public int getTankCapacity(int tank) { return inner.getTankCapacity(tank); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return inner.isFluidValid(tank, stack); }
            @Override public int fill(FluidStack resource, IFluidHandler.FluidAction action) { return 0; }
            @Override public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) { return inner.drain(resource, action); }
            @Override public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) { return inner.drain(maxDrain, action); }
        };
    }
}

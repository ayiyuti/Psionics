package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldFluidTankBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.SlotItemHandler;

public class GoldFluidTankMenu extends AbstractContainerMenu {
    private final GoldFluidTankBlockEntity be;

    public GoldFluidTankMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (GoldFluidTankBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GoldFluidTankMenu(int id, Inventory inv, GoldFluidTankBlockEntity be) {
        super(GoldWorks.TANK_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 装液口 (79,35)：只放空桶，装满一桶留在原格
        this.addSlot(new SlotItemHandler(be.getItems(), 0, 79, 35) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BUCKET);
            }
        });
        // 倒液口 (97,35)：只放含液体的桶，倒完变空桶留在原格
        this.addSlot(new SlotItemHandler(be.getItems(), 1, 97, 35) {
            @Override public boolean mayPlace(ItemStack stack) {
                return FluidUtil.getFluidContained(stack).isPresent();
            }
        });

        // 玩家背包 3 行 + 快捷栏
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getFluidAmount() { return be.getDisplayFluidAmount(); }
    public int getTankCapacity() { return be.getGroupCapacity(); }
    public int getGroupSize() { return be.getGroupSize(); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 0, 2, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}

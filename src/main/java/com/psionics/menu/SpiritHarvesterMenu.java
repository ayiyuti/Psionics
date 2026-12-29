package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritHarvesterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** 灵脉采集井界面：3x3 产物缓冲（只出不进）+ 玩家背包 */
public class SpiritHarvesterMenu extends AbstractContainerMenu {
    private final SpiritHarvesterBlockEntity be;

    public SpiritHarvesterMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (SpiritHarvesterBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SpiritHarvesterMenu(int id, Inventory inv, SpiritHarvesterBlockEntity be) {
        super(GoldWorks.HARVESTER_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 3x3 产物缓冲，放 (62,17) 起
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 3; ++col)
                this.addSlot(new SlotItemHandler(be.getItems(), row * 3 + col, 62 + col * 18, 17 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) { return false; } // 只出不进
                });

        // 玩家背包 3 行 + 快捷栏
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getEnergy() { return be.getEnergyStored(); }
    public int getMaxEnergy() { return SpiritHarvesterBlockEntity.CAPACITY; }
    public boolean isSilkTouch() { return be.isSilkTouch(); }

    /** 按钮 0：切换精准采集 */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0) {
            be.setSilkTouch(!be.isSilkTouch());
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 9) {
            if (!this.moveItemStackTo(stack, 9, 45, true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY; // 缓冲只出不进
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) { return true; }
}

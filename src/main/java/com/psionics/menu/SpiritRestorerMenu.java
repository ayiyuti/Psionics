package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritRestorerBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class SpiritRestorerMenu extends AbstractContainerMenu {
    private final SpiritRestorerBlockEntity be;

    public SpiritRestorerMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (SpiritRestorerBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SpiritRestorerMenu(int id, Inventory inv, SpiritRestorerBlockEntity be) {
        super(GoldWorks.SPIRIT_RESTORER_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 灵能粉格 (79,17)、输出格 (133,35)
        this.addSlot(new SlotItemHandler(be.getItems(), 0, 79, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return be.getItems().isItemValid(0, stack); }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 1, 133, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        // 玩家背包 3 行 + 快捷栏
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getProgress() { return be.get(0); }
    public int getTotalTime() { return be.get(1); }
    public int getEnergyStored() { return be.get(2); }
    public int getEnergyCapacity() { return be.get(3); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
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

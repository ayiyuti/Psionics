package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldCoinGeneratorBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.psionics.coin.CoinRegistry;
import net.minecraftforge.items.SlotItemHandler;

public class GoldCoinGeneratorMenu extends AbstractContainerMenu {
    private final GoldCoinGeneratorBlockEntity be;

    public GoldCoinGeneratorMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (GoldCoinGeneratorBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GoldCoinGeneratorMenu(int id, Inventory inv, GoldCoinGeneratorBlockEntity be) {
        super(GoldWorks.GENERATOR_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 投币口 (62,40) 和备用格 (62,64)，只收金币
        this.addSlot(new SlotItemHandler(be.getItems(), 0, 62, 40) {
            @Override public boolean mayPlace(ItemStack stack) { return CoinRegistry.isCoin(stack); }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 1, 62, 64) {
            @Override public boolean mayPlace(ItemStack stack) { return CoinRegistry.isCoin(stack); }
        });

        // 玩家背包 3 行 + 快捷栏（和贴图坐标一致）
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getEnergy() {
        return be.getEnergyStored();
    }

    public int getMaxEnergy() {
        return GoldCoinGeneratorBlockEntity.CAPACITY;
    }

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

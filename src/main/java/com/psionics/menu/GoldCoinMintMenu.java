package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldCoinMintBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.SlotItemHandler;

public class GoldCoinMintMenu extends AbstractContainerMenu {
    private final GoldCoinMintBlockEntity be;

    public GoldCoinMintMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (GoldCoinMintBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GoldCoinMintMenu(int id, Inventory inv, GoldCoinMintBlockEntity be) {
        super(GoldWorks.MINT_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 进液口 (56,35)：液态钱币桶倒液；模板格 (79,57)；产物输出格 (102,35)；出液口 (120,35)：空桶装液
        this.addSlot(new SlotItemHandler(be.getItems(), 0, 56, 35) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() == GoldWorks.MOLTEN_COIN_BUCKET.get();
            }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 1, 79, 57) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(GoldWorks.COIN_MOLD.get()) || stack.is(GoldWorks.INGOT_MOLD.get());
            }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 2, 102, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 3, 120, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(Items.BUCKET); }
        });

        // 玩家背包 3 行 + 快捷栏
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getMintProgress() { return be.get(0); }
    public int getMintTimeTotal() { return be.get(1); }
    public int getFluidAmount() { return be.getDisplayFluidAmount(); }
    public int getTankCapacity() { return GoldCoinMintBlockEntity.TANK_CAPACITY; }
    public int getEnergyStored() { return be.get(3); }
    public int getEnergyCapacity() { return be.get(4); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 4) {
            if (!this.moveItemStackTo(stack, 4, 39, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 0, 4, false)) return ItemStack.EMPTY;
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

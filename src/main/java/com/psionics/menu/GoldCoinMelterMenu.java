package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldCoinMelterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.psionics.coin.CoinRegistry;
import net.minecraftforge.items.SlotItemHandler;

public class GoldCoinMelterMenu extends AbstractContainerMenu {
    private final GoldCoinMelterBlockEntity be;

    public GoldCoinMelterMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (GoldCoinMelterBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public GoldCoinMelterMenu(int id, Inventory inv, GoldCoinMelterBlockEntity be) {
        super(GoldWorks.MELTER_MENU.get(), id);
        this.be = be;
        this.addDataSlots(be);

        // 钱币入口 (56,35)、进液口 (102,35)：液态钱币桶倒液、出液口 (120,35)：空桶装液
        this.addSlot(new SlotItemHandler(be.getItems(), 0, 56, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return be.isMeltInput(stack); }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 1, 102, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() == GoldWorks.MOLTEN_COIN_BUCKET.get(); }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), 2, 120, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(net.minecraft.world.item.Items.BUCKET); }
        });

        // 玩家背包 3 行 + 快捷栏
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public int getMeltProgress() { return be.get(0); }
    public int getMeltTimeTotal() { return be.get(1); }
    public int getFluidAmount() { return be.getDisplayFluidAmount(); }
    public int getTankCapacity() { return GoldCoinMelterBlockEntity.TANK_CAPACITY; }
    public int getEnergyStored() { return be.get(3); }
    public int getEnergyCapacity() { return be.get(4); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 3) {
            if (!this.moveItemStackTo(stack, 3, 38, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 0, 3, false)) return ItemStack.EMPTY;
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

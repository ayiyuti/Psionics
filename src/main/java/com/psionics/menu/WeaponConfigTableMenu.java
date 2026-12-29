package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.WeaponConfigTableBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/**
 * 武器配置台菜单。
 * 槽位：0=枪，1=染色罐，2..19=弹匣，20=弹匣升级，21=核心升级，22..57=玩家背包。
 */
public class WeaponConfigTableMenu extends AbstractContainerMenu {
    private final WeaponConfigTableBlockEntity be;

    public WeaponConfigTableMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (WeaponConfigTableBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public WeaponConfigTableMenu(int id, Inventory inv, WeaponConfigTableBlockEntity be) {
        super(GoldWorks.WEAPON_CONFIG_MENU.get(), id);
        this.be = be;

        // 枪槽
        this.addSlot(new SlotItemHandler(be.getItems(), WeaponConfigTableBlockEntity.GUN_SLOT, 80, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return be.isItemValid(WeaponConfigTableBlockEntity.GUN_SLOT, stack); }
        });
        // 染色罐口
        this.addSlot(new SlotItemHandler(be.getItems(), WeaponConfigTableBlockEntity.COLOR_SLOT, 26, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return be.isItemValid(WeaponConfigTableBlockEntity.COLOR_SLOT, stack); }
        });
        // 弹匣口 18 格（2 行 × 9）
        for (int i = 0; i < 18; i++) {
            int slot = WeaponConfigTableBlockEntity.MAG_FIRST + i;
            int col = i % 9;
            int row = i / 9;
            this.addSlot(new SlotItemHandler(be.getItems(), slot, 8 + col * 18, 40 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return be.isItemValid(slot, stack); }
            });
        }
        // 升级口
        this.addSlot(new SlotItemHandler(be.getItems(), WeaponConfigTableBlockEntity.MAG_PLUGIN_SLOT, 134, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return be.isItemValid(WeaponConfigTableBlockEntity.MAG_PLUGIN_SLOT, stack); }
        });
        this.addSlot(new SlotItemHandler(be.getItems(), WeaponConfigTableBlockEntity.CORE_PLUGIN_SLOT, 152, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return be.isItemValid(WeaponConfigTableBlockEntity.CORE_PLUGIN_SLOT, stack); }
        });

        // 玩家背包 3 行 + 快捷栏（槽位 22..57）
        for (int row = 0; row < 3; ++row)
            for (int col = 0; col < 9; ++col)
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; ++col)
            this.addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }

    public WeaponConfigTableBlockEntity getBe() {
        return be;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlots = WeaponConfigTableBlockEntity.SLOTS;
        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, machineSlots, machineSlots + 36, true)) return ItemStack.EMPTY;
        } else {
            // 枪 → 枪槽；染色罐 → 染色口；术式弹 → 弹匣；升级 → 升级口
            if (!this.moveItemStackTo(stack, 0, machineSlots, false)) return ItemStack.EMPTY;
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

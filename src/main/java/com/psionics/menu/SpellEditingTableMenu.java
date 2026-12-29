package com.psionics.menu;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpellEditingTableBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * 术式编辑台菜单（PSI 风格纯图形版）。
 * 界面没有任何物品槽与背包栏：画布数据存在方块实体里，
 * 通过 UpdateGridPacket 同步修改，编译直接消耗玩家背包材料。
 */
public class SpellEditingTableMenu extends AbstractContainerMenu {
    private final SpellEditingTableBlockEntity be;

    public SpellEditingTableMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (SpellEditingTableBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public SpellEditingTableMenu(int id, Inventory inv, SpellEditingTableBlockEntity be) {
        super(GoldWorks.SPELL_EDITING_MENU.get(), id);
        this.be = be;
    }

    public SpellEditingTableBlockEntity getBe() { return be; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}

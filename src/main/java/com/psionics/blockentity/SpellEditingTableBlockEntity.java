package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.item.SpellPieceItem;
import com.psionics.menu.SpellEditingTableMenu;
import com.psionics.spell.SpellGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/**
 * 术式编辑台方块实体（PSI 风格纯图形版）。
 *
 * 界面不再有物品槽与背包栏：片段通过右键菜单直接选择（无需持有片段物品），
 * 编译时直接从玩家背包消耗 1 个空术式弹 + 每个效果片段 1 份灵能粉，
 * 产物术式弹直接进玩家背包（满了掉落地面）。
 * 画布数据存在方块实体里（随存档保留）。
 * 旧版的 items 槽位仅保留用于读旧存档与破坏时掉落。
 */
public class SpellEditingTableBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOTS = 11;
    public static final int BLANK_SLOT = 0;
    public static final int DUST_SLOT = 1;
    public static final int RACK_FIRST = 2;
    public static final int RACK_LAST = 9;
    public static final int OUTPUT_SLOT = 10;

    /** 画布尺寸：12 列 × 12 行（PSI 式大画布） */
    public static final int GRID_W = 12;
    public static final int GRID_H = 12;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == BLANK_SLOT) return stack.is(GoldWorks.BLANK_SPELL_ROUND.get());
            if (slot == DUST_SLOT) return stack.is(GoldWorks.SPIRIT_DUST.get());
            if (slot >= RACK_FIRST && slot <= RACK_LAST) return stack.getItem() instanceof SpellPieceItem;
            return false; // 输出格不能塞东西
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            // 旧存档只存过 4 格：容量固定为当前版本槽数，避免读档后越界崩溃
            var list = nbt.getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND);
            setSize(SLOTS);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int slot = entry.contains("Slot") ? entry.getInt("Slot") : i;
                if (slot >= 0 && slot < SLOTS) {
                    setStackInSlot(slot, ItemStack.of(entry.getCompound("Stack")));
                }
            }
        }
    };

    /** 画布上的术式图（随存档保留） */
    private SpellGraph grid = new SpellGraph();

    public SpellEditingTableBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPELL_EDITING_BE.get(), pos, state);
    }

    public ItemStackHandler getItems() { return items; }

    public SpellGraph getGrid() { return grid; }

    public void setGrid(SpellGraph g) {
        this.grid = g;
        setChanged();
        // 把画布推送给打开界面的客户端
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * 编译：校验画布，从玩家背包消耗 1 空弹 + 效果片段数份灵能粉，术式弹直接进玩家背包。
     * 返回错误提示，null = 成功。
     */
    public String compile(Player player) {
        SpellGraph snapshot = new SpellGraph();
        for (SpellGraph.Piece p : grid.pieces) {
            SpellGraph.Piece copy = new SpellGraph.Piece(p.id, p.x, p.y);
            copy.link = p.link;
            copy.mods.addAll(p.mods);
            snapshot.pieces.add(copy);
        }
        snapshot.attachModifiers();
        String err = snapshot.validate();
        if (err != null) return err;

        // 统计玩家背包材料
        var inv = player.getInventory();
        int blanks = 0, dust = 0;
        for (ItemStack s : inv.items) {
            if (s.is(GoldWorks.BLANK_SPELL_ROUND.get())) blanks += s.getCount();
            if (s.is(GoldWorks.SPIRIT_DUST.get())) dust += s.getCount();
        }
        int dustNeed = (int) snapshot.pieces.stream().filter(p -> SpellGraph.isEffect(p.id)).count();
        if (blanks < 1) return "需要一个空术式弹";
        if (dust < dustNeed) return "需要 " + dustNeed + " 份灵能粉";

        // 贪心消耗
        consume(player.getInventory(), GoldWorks.BLANK_SPELL_ROUND.get(), 1);
        consume(player.getInventory(), GoldWorks.SPIRIT_DUST.get(), dustNeed);

        ItemStack product = new ItemStack(GoldWorks.SPELL_ROUND.get());
        product.getOrCreateTag().put("SpellGraph", snapshot.save());
        product.getOrCreateTag().putString("Spell", snapshot.executionOrder().get(0).id); // 兼容旧显示
        if (!player.getInventory().add(product)) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), product);
        }
        return null;
    }

    private static void consume(net.minecraft.world.entity.player.Inventory inv, net.minecraft.world.item.Item item, int count) {
        for (int i = 0; i < inv.items.size() && count > 0; i++) {
            ItemStack s = inv.items.get(i);
            if (s.is(item)) {
                int take = Math.min(count, s.getCount());
                s.shrink(take);
                count -= take;
            }
        }
    }

    /**
     * 手持空术式弹右键编辑台：直接按当前画布编译这一发。
     * 消耗手上 1 个空弹 + 每效果 1 份灵能粉，产物进背包（满了掉落）。
     * 返回错误提示，null = 成功。
     */
    public String compileFromHand(Player player) {
        SpellGraph snapshot = new SpellGraph();
        for (SpellGraph.Piece p : grid.pieces) {
            SpellGraph.Piece copy = new SpellGraph.Piece(p.id, p.x, p.y);
            copy.link = p.link;
            copy.mods.addAll(p.mods);
            snapshot.pieces.add(copy);
        }
        snapshot.attachModifiers();
        String err = snapshot.validate();
        if (err != null) return err;

        var inv = player.getInventory();
        int dust = 0;
        for (ItemStack s : inv.items) {
            if (s.is(GoldWorks.SPIRIT_DUST.get())) dust += s.getCount();
        }
        int dustNeed = (int) snapshot.pieces.stream().filter(p -> SpellGraph.isEffect(p.id)).count();
        if (dust < dustNeed) return "需要 " + dustNeed + " 份灵能粉";

        consume(inv, GoldWorks.SPIRIT_DUST.get(), dustNeed);

        ItemStack product = new ItemStack(GoldWorks.SPELL_ROUND.get());
        product.getOrCreateTag().put("SpellGraph", snapshot.save());
        product.getOrCreateTag().putString("Spell", snapshot.executionOrder().get(0).id);
        if (!player.getInventory().add(product)) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), product);
        }
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpellEditingTableBlockEntity be) {
        // 完整版：编译由按钮触发，无需 tick 逻辑
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpellEditingTableMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.put("Grid", grid.save());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        grid = tag.contains("Grid") ? SpellGraph.load(tag.getCompound("Grid")) : new SpellGraph();
    }
}

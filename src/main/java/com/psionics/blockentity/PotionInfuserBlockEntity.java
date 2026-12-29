package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * 药剂灌注器：模组内量产灵能魔药的机器。
 * 灵能球术式弹命中充入灵能（和精魄复制阵同一套接灵能方式），
 * 攒够 100 灵能 + 1 个玻璃瓶，就灌注出一瓶灵能魔药。
 * 没装铁魔法时灵能魔药不存在，机器只充能不出药（不会崩）。
 * 物品格：0 = 玻璃瓶入口，1 = 成品出口；漏斗/管道可塞瓶、可取药。
 */
public class PotionInfuserBlockEntity extends BlockEntity {

    // ===== 数值想改就改这里 =====
    /** 灵能存储上限 */
    public static final int CAPACITY = 1000;
    /** 灌注一瓶消耗的灵能 */
    public static final int SPIRIT_PER_CRAFT = 100;
    /** 灌注一瓶的时间（tick） */
    public static final int CRAFT_TIME = 100;

    private ItemStack bottle = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;

    /** 已充入的灵能 */
    private int charge = 0;
    private int progress = 0;

    // ===== 自动化接口：漏斗/管道只能塞玻璃瓶（槽0）、只能取成品（槽1）=====
    private final ItemStackHandler autoItems = new ItemStackHandler(2) {
        @Override public int getSlots() { return 2; }
        @Override public ItemStack getStackInSlot(int slot) { return slot == 0 ? bottle : output; }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.getItem() != Items.GLASS_BOTTLE) return stack;
            if (bottle.isEmpty()) {
                if (!simulate) { bottle = stack.copy(); bottle.setCount(1); setChanged(); }
                stack.shrink(1);
                return stack.getCount() <= 0 ? ItemStack.EMPTY : stack;
            }
            if (bottle.getCount() >= bottle.getMaxStackSize()) return stack;
            if (!simulate) { bottle.grow(1); stack.shrink(1); setChanged(); }
            return stack.getCount() <= 0 ? ItemStack.EMPTY : stack;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || output.isEmpty()) return ItemStack.EMPTY;
            ItemStack taken = output.copy();
            taken.setCount(Math.min(amount, output.getCount()));
            if (!simulate) {
                output.shrink(taken.getCount());
                setChanged();
            }
            return taken;
        }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.getItem() == Items.GLASS_BOTTLE;
        }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    public PotionInfuserBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.POTION_INFUSER_BE.get(), pos, state);
    }

    public int getCharge() { return charge; }
    public int getProgress() { return progress; }
    public ItemStack getBottle() { return bottle; }
    public ItemStack getOutput() { return output; }

    /** 灵能球命中：充入灵能，返回实际吸收量 */
    public int receiveSpirit(int amount) {
        if (amount <= 0) return 0;
        int before = charge;
        charge = Math.min(CAPACITY, charge + amount);
        int used = charge - before;
        if (used > 0) setChanged();
        return used;
    }

    /** 手动塞玻璃瓶（返回是否成功） */
    public boolean insertBottle(ItemStack stack) {
        if (stack.getItem() != Items.GLASS_BOTTLE) return false;
        if (bottle.getCount() >= bottle.getMaxStackSize() && !bottle.isEmpty()) return false;
        if (bottle.isEmpty()) {
            bottle = stack.copy();
            bottle.setCount(stack.getCount());
        } else {
            bottle.grow(1);
        }
        setChanged();
        return true;
    }

    /** 取走成品 */
    public ItemStack takeOutput() {
        ItemStack out = output;
        output = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    public boolean isPotionAvailable() {
        return GoldWorks.HAS_IRONS_SPELLBOOKS && GoldWorks.SPIRIT_MANA_POTION.isPresent();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PotionInfuserBlockEntity be) {
        boolean wasLit = state.getValue(com.psionics.block.PotionInfuserBlock.LIT);

        boolean canCraft = be.isPotionAvailable()
                && be.charge >= SPIRIT_PER_CRAFT
                && !be.bottle.isEmpty()
                && (be.output.isEmpty()
                    || (be.output.getItem() == GoldWorks.SPIRIT_MANA_POTION.get()
                        && be.output.getCount() < be.output.getMaxStackSize()));

        if (canCraft) {
            be.progress++;
            if (be.progress >= CRAFT_TIME) {
                be.progress = 0;
                be.charge -= SPIRIT_PER_CRAFT;
                be.bottle.shrink(1);
                if (be.output.isEmpty()) {
                    be.output = new ItemStack(GoldWorks.SPIRIT_MANA_POTION.get(), 1);
                } else {
                    be.output.grow(1);
                }
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.END_ROD,
                            pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            6, 0.2, 0.3, 0.2, 0.02);
                }
                level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW,
                        SoundSource.BLOCKS, 0.7F, 1.2F);
            }
        } else {
            be.progress = 0;
        }

        if (canCraft != wasLit) {
            level.setBlock(pos, state.setValue(com.psionics.block.PotionInfuserBlock.LIT, canCraft), 3);
        }
        be.setChanged();
    }

    public void dropContents(Level level, BlockPos pos) {
        if (!bottle.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bottle);
        if (!output.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), output);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return autoItemsLazy.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        autoItemsLazy.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Charge", charge);
        tag.putInt("Progress", progress);
        if (!bottle.isEmpty()) tag.put("Bottle", bottle.save(new CompoundTag()));
        if (!output.isEmpty()) tag.put("Output", output.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        charge = tag.getInt("Charge");
        progress = tag.getInt("Progress");
        bottle = tag.contains("Bottle") ? ItemStack.of(tag.getCompound("Bottle")) : ItemStack.EMPTY;
        output = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
    }
}

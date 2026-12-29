package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.SpiritCrusherBlock;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.SpiritCrusherMenu;
import com.psionics.util.FilterHandlers;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class SpiritCrusherBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int CAPACITY = 50_000;   // 存电上限（FE）
    public static final int MAX_RECEIVE = 1024;  // 每 tick 最多接受输入
    public static final int MAX_PULL = 512;      // 每 tick 最多从相邻机器拉电

    // 档位配方：投入原石数 / 产出灵能粉数 / 时长 tick / 总耗电
    // 基础档吃灵能金原石；高能档吃纯净灵能金原石（灵能催化机的产物）
    public static final int BASIC_RAW = 1, BASIC_DUST = 1, BASIC_TIME = 200, BASIC_FE = 2_000;
    public static final int ADVANCED_RAW = 2, ADVANCED_DUST = 5, ADVANCED_TIME = 400, ADVANCED_FE = 12_000;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 2) return false; // 输出格不能塞东西
            if (slot == 1) return false; // 预留格：现在没有机器用它
            if (tier() == SpiritCrusherBlock.Tier.ADVANCED) return stack.is(inputItem());
            return isCrushableRaw(stack); // 基础档：灵能金原石或任意模组粗矿
        }
    };

    // 自动化接口：漏斗/管道只能塞原料，只能取成品
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!items.isItemValid(slot, stack)) return stack;
            return items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 2) return ItemStack.EMPTY; // 原料和催化剂不能被管道抽走
            return items.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return items.isItemValid(slot, stack); }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // ===== 能量：只进不出的内部缓冲，同时每 tick 从相邻机器拉电 =====
    private class MachineEnergy extends EnergyStorage {
        MachineEnergy() { super(CAPACITY, MAX_RECEIVE, 0); }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            int removed = Math.min(energy, maxExtract);
            if (!simulate) energy -= removed;
            return removed;
        }
        void setEnergy(int value) { energy = Math.min(capacity, Math.max(0, value)); }
    }

    private final MachineEnergy energy = new MachineEnergy();
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> energy);

    // 扳手按面模式包装的物品接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    private int progress = 0;
    // 客户端收到的总耗时（数据槽同步），进度条分母用
    private int syncedTime = BASIC_TIME;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public SpiritCrusherBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_CRUSHER_BE.get(), pos, state);
    }

    public SpiritCrusherBlock.Tier tier() {
        return getBlockState().getBlock() instanceof SpiritCrusherBlock b
                ? b.getTier() : SpiritCrusherBlock.Tier.BASIC;
    }

    /** 当前档位吃的原料：基础档 = 灵能金原石，高能档 = 纯净灵能金原石 */
    private Item inputItem() {
        return tier() == SpiritCrusherBlock.Tier.ADVANCED
                ? GoldWorks.PURIFIED_SPIRIT_GOLD.get() : GoldWorks.RAW_SPIRIT_GOLD.get();
    }

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    // ===== 通用粗矿 → 矿物粉 映射（兼容所有模组，仅基础档）=====
    // 优先级：forge:raw_materials/<材料> 标签或 raw_<材料> 命名
    //        → forge:dusts/<材料> 标签 → 同命名空间 dust_<材料> / <材料>_dust → minecraft:dust_<材料>
    private static final java.util.concurrent.ConcurrentHashMap<Item, java.util.Optional<Item>> DUST_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /** 这块粗矿能不能磨？灵能金原石永远可以，其他粗矿要能找到对应矿物粉。 */
    public static boolean isCrushableRaw(ItemStack stack) {
        return resolveDust(stack).isPresent();
    }

    /** 解析粗矿对应的矿物粉；灵能金原石 → 灵能粉，其他按标签和命名规则猜。 */
    public static java.util.Optional<Item> resolveDust(ItemStack raw) {
        if (raw.isEmpty()) return java.util.Optional.empty();
        if (raw.is(GoldWorks.RAW_SPIRIT_GOLD.get())) return java.util.Optional.of(GoldWorks.SPIRIT_DUST.get());
        return DUST_CACHE.computeIfAbsent(raw.getItem(), SpiritCrusherBlockEntity::computeDust);
    }

    private static java.util.Optional<Item> computeDust(Item raw) {
        String material = null;
        // 1) 物品挂在 forge:raw_materials/<材料> 标签下
        material = raw.builtInRegistryHolder().tags()
                .map(TagKey::location)
                .filter(id -> "forge".equals(id.getNamespace()) && id.getPath().startsWith("raw_materials/"))
                .map(id -> id.getPath().substring("raw_materials/".length()))
                .findFirst().orElse(null);
        // 2) 名字猜测：raw_<材料>
        if (material == null) {
            String path = BuiltInRegistries.ITEM.getKey(raw).getPath();
            if (path.startsWith("raw_")) material = path.substring(4);
        }
        if (material == null || material.isEmpty()) return java.util.Optional.empty();
        // a) forge:dusts/<材料> 标签里有货就取第一个
        var holders = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "dusts/" + material)));
        if (holders.isPresent() && holders.get().size() > 0) {
            return java.util.Optional.of(holders.get().stream().findFirst().orElseThrow().value());
        }
        String ns = BuiltInRegistries.ITEM.getKey(raw).getNamespace();
        // b) 同命名空间 dust_<材料> / <材料>_dust
        Item dust = BuiltInRegistries.ITEM.get(new ResourceLocation(ns, "dust_" + material));
        if (dust != net.minecraft.world.item.Items.AIR) return java.util.Optional.of(dust);
        dust = BuiltInRegistries.ITEM.get(new ResourceLocation(ns, material + "_dust"));
        if (dust != net.minecraft.world.item.Items.AIR) return java.util.Optional.of(dust);
        // c) minecraft:dust_<材料>
        dust = BuiltInRegistries.ITEM.get(new ResourceLocation("minecraft", "dust_" + material));
        if (dust != net.minecraft.world.item.Items.AIR) return java.util.Optional.of(dust);
        return java.util.Optional.empty();
    }

    // ===== 当前档位的配方数值 =====
    private int rawNeeded() {
        return tier() == SpiritCrusherBlock.Tier.ADVANCED ? ADVANCED_RAW : BASIC_RAW;
    }

    private int dustPerCraft() {
        return tier() == SpiritCrusherBlock.Tier.ADVANCED ? ADVANCED_DUST : BASIC_DUST;
    }

    private int craftTime() {
        return tier() == SpiritCrusherBlock.Tier.ADVANCED ? ADVANCED_TIME : BASIC_TIME;
    }

    private int craftEnergy() {
        return tier() == SpiritCrusherBlock.Tier.ADVANCED ? ADVANCED_FE : BASIC_FE;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritCrusherBlockEntity be) {
        boolean wasLit = state.getValue(SpiritCrusherBlock.LIT);

        be.pullEnergy(level, pos);
        be.autoOutput(level, pos);
        be.autoInput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int totalTime = CurseHelper.time(be.craftTime(), mode);
        // 每 tick 电耗向上取整，整轮略多一点点，可忽略
        int fePerTick = (int) Math.ceil(be.craftEnergy() / (double) be.craftTime());

        ItemStack input = be.items.getStackInSlot(0);
        ItemStack output = be.items.getStackInSlot(2);

        // 这次磨的是什么粗矿，就出什么矿物粉（高能档固定灵能粉）
        Item dustOut = be.tier() == SpiritCrusherBlock.Tier.ADVANCED
                ? GoldWorks.SPIRIT_DUST.get()
                : resolveDust(input).orElse(null);
        // 原料够不够一份
        boolean hasInput = dustOut != null && input.getCount() >= be.rawNeeded();
        // 产出（受诅咒减半/反转加倍）放得下吗
        int dust = CurseHelper.output(be.dustPerCraft(), mode);
        boolean fits = dust > 0
                && (output.isEmpty()
                    || (dustOut != null
                        && output.getItem() == dustOut
                        && output.getCount() + dust <= output.getMaxStackSize()));
        // 电够这一 tick 吗
        boolean hasEnergy = be.energy.getEnergyStored() >= fePerTick;

        boolean canCrush = hasInput && fits && hasEnergy;
        if (canCrush) {
            be.energy.extractEnergy(fePerTick, false);
            be.progress++;
            if (be.progress >= totalTime) {
                be.progress = 0;
                input.shrink(be.rawNeeded());
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：产物直接消失，原石白碎了
                } else {
                    int bonus = CurseHelper.rollBonus(mode, level) ? dust : 0;
                    int grown = dust + bonus;
                    if (output.isEmpty()) {
                        ItemStack out = new ItemStack(dustOut, grown);
                        be.items.setStackInSlot(2, out);
                    } else {
                        output.grow(grown);
                    }
                }
                if (CurseHelper.rollExplode(mode, level)) {
                    CurseHelper.explode(level, pos);
                    return;
                }
            }
        } else {
            be.progress = 0;
        }

        boolean lit = canCrush;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(SpiritCrusherBlock.LIT, lit), 3);
        }
        be.setChanged();
    }

    // ===== 被动拉电：从相邻机器的电能接口拉电（发电机等）=====
    private void pullEnergy(Level level, BlockPos pos) {
        int space = CAPACITY - energy.getEnergyStored();
        if (space <= 0) return;
        for (Direction dir : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            var src = neighbor.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).orElse(null);
            if (src == null || !src.canExtract()) continue;
            int got = src.extractEnergy(Math.min(MAX_PULL, space), false);
            if (got > 0) {
                energy.receiveEnergy(got, false);
                space -= got;
                if (space <= 0) return;
            }
        }
    }

    // ===== 被动输出：把灵能粉推进相邻容器（扳手设为输入/关闭的面不推）=====
    private void autoOutput(Level level, BlockPos pos) {
        ItemStack output = items.getStackInSlot(2);
        if (output.isEmpty()) return;
        for (Direction dir : Direction.values()) {
            int mode = faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_INPUT || mode == IWrenchConfigurable.MODE_NONE) continue;
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            IItemHandler handler = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).orElse(null);
            if (handler == null) continue;
            for (int s = 0; s < handler.getSlots(); s++) {
                ItemStack remain = handler.insertItem(s, output, true);
                if (remain.getCount() < output.getCount()) {
                    ItemStack realRemain = handler.insertItem(s, output, false);
                    items.setStackInSlot(2, realRemain);
                    if (realRemain.isEmpty()) return;
                    output = realRemain;
                }
            }
        }
    }

    // ===== 被动输入：从相邻容器拉原料 =====
    private void autoInput(Level level, BlockPos pos) {
        if (tier() == SpiritCrusherBlock.Tier.ADVANCED) {
            tryPull(level, pos, 0, stack -> stack.is(inputItem())); // 高能档只吃纯净灵能金原石
        } else {
            tryPull(level, pos, 0, SpiritCrusherBlockEntity::isCrushableRaw); // 基础档：灵能金原石或任意模组粗矿
        }
    }

    private void tryPull(Level level, BlockPos pos, int slot, java.util.function.Predicate<ItemStack> want) {
        ItemStack current = items.getStackInSlot(slot);
        if (current.getCount() >= current.getMaxStackSize() && !current.isEmpty()) return;
        for (Direction dir : Direction.values()) {
            int mode = faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_OUTPUT || mode == IWrenchConfigurable.MODE_NONE) continue;
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            IItemHandler handler = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).orElse(null);
            if (handler == null) continue;
            for (int s = 0; s < handler.getSlots(); s++) {
                ItemStack stack = handler.getStackInSlot(s);
                if (stack.isEmpty() || !want.test(stack)) continue;
                if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) continue;
                ItemStack taken = handler.extractItem(s, 1, false);
                if (taken.isEmpty()) continue;
                ItemStack remain = items.insertItem(slot, taken, false);
                if (!remain.isEmpty()) handler.insertItem(s, remain, false); // 保险：塞不进就还回去
                return;
            }
        }
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    // ===== 扳手：按面切换 双向/输入/输出/关闭 =====
    @Override
    public int cycleFaceMode(Direction face) {
        int i = face.ordinal();
        faceModes[i] = (faceModes[i] + 1) % 4;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        return faceModes[i];
    }

    @Override
    public int faceMode(Direction side) {
        return side == null ? IWrenchConfigurable.MODE_BOTH : faceModes[side.ordinal()];
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            int mode = faceMode(side);
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return itemInsertLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return itemExtractLazy.cast();
            return autoItemsLazy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        autoItemsLazy.invalidate();
        energyLazy.invalidate();
        itemInsertLazy.invalidate();
        itemExtractLazy.invalidate();
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpiritCrusherMenu(id, inv, this);
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> progress;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(craftTime(), CurseHelper.getMode(level, owner))
                    : syncedTime;
            case 2 -> energy.getEnergyStored();
            case 3 -> CAPACITY;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时会调用这里，把值写回字段，界面才能动
        switch (index) {
            case 0 -> progress = value;
            case 1 -> syncedTime = value;
            // 2/3 电量由数据槽自动同步，客户端只读
        }
    }

    @Override
    public int getCount() {
        return 4;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Progress", progress);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        progress = tag.getInt("Progress");
        energy.setEnergy(tag.getInt("Energy"));
        if (tag.contains("FaceModes")) {
            int[] arr = tag.getIntArray("FaceModes");
            for (int i = 0; i < Math.min(6, arr.length); i++) faceModes[i] = arr[i];
        }
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    // ===== 把模式变化推送给客户端（否则客户端副本永远是最初的默认值）=====
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}

package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.SpiritHarvesterCoreBlock;
import com.psionics.block.MachineFrameBlock;
import com.psionics.block.SpiritVeinBlock;
import com.psionics.menu.SpiritHarvesterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 灵脉采集井核心：3x3 基座 + 核心成型后，通电开采以核心所在区块为中心的 3x3 区块内的灵脉。
 * 每 2000 FE 开采一块，原石按档位（1/2/4）存入内部缓冲。
 * 扫描用游标轮转 48x48 列（每 tick 16 列），断电续扫不重复。
 */
public class SpiritHarvesterBlockEntity extends BlockEntity implements MenuProvider, ContainerData {
    public static final int CAPACITY = 200_000;   // 存电上限
    public static final int FE_PER_VEIN = 2_000;  // 每开采一块灵脉消耗
    public static final int MAX_RECEIVE = 1024;   // 每 tick 最多接受输入
    public static final int SCAN_COLUMNS_PER_TICK = 8; // 每 tick 扫描列数
    public static final int SOURCE_INTERVAL = 60;      // 泉源模式：每 60 tick（3 秒）产出 1 个
    public static final int SOURCE_FE_PER_ITEM = 1_000; // 泉源模式：每产出 1 个消耗
    public static final int AREA = 3;             // 3x3 区块

    private final ItemStackHandler items = new ItemStackHandler(9) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return false; } // 只出不进
    };

    private final MachineEnergy energy = new MachineEnergy();
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> energy);
    private final LazyOptional<net.minecraftforge.items.IItemHandler> itemLazy =
            LazyOptional.of(() -> items);
    private java.util.UUID owner;

    // 扫描游标：0..47（3x3 区块 = 48x48 列），每列整列扫描
    private int scanX = 0, scanZ = 0;
    private boolean formed = false;
    private boolean silkTouch = false; // 精准采集：直接采下灵脉方块本身
    // 升级插孔计数（结构检查时统计，同种叠加）
    private int speedSockets = 0, energySockets = 0, fortuneSockets = 0, silkSockets = 0;
    private int sourceCooldown = 0;    // 泉源模式产出倒计时
    private int structureCheckCooldown = 0;

    public SpiritHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.HARVESTER_BE.get(), pos, state);
    }

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }
    public ItemStackHandler getItems() { return items; }
    public int getEnergyStored() { return energy.getEnergyStored(); }
    public boolean isSilkTouch() { return silkTouch; }
    public void setSilkTouch(boolean v) { silkTouch = v; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritHarvesterBlockEntity be) {
        // 每 20 tick 检查一次结构（9 次查询，便宜）
        if (be.structureCheckCooldown-- <= 0) {
            be.structureCheckCooldown = 20;
            boolean ok = be.checkStructure(level, pos);
            if (ok != be.formed) {
                be.formed = ok;
                level.setBlock(pos, state.setValue(SpiritHarvesterCoreBlock.FORMED, ok), 3);
            }
            // 基座状态每轮校正：成型时 9 个基座全部隐藏；拐角位标记 CORNER，
            // 渲染金色机身 + 模块彩芯；边位保持隐形，由核心大模型渲染矮墙。
            // 每轮都跑，可自动修复旧版本的遗留状态
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos framePos = pos.below().offset(dx, 0, dz);
                    BlockState fs = level.getBlockState(framePos);
                    if (fs.getBlock() instanceof MachineFrameBlock) {
                        boolean corner = dx != 0 && dz != 0;
                        if (fs.getValue(MachineFrameBlock.HIDDEN) != ok
                                || fs.getValue(MachineFrameBlock.CORNER) != corner) {
                            level.setBlock(framePos, fs
                                    .setValue(MachineFrameBlock.HIDDEN, ok)
                                    .setValue(MachineFrameBlock.CORNER, corner), 3);
                        }
                    }
                }
            }
        }
        if (!be.formed) return;

        // 泉源模式：正下方是灵脉泉源或涌泉时，不扫描区块，改为周期性直接产出
        if (be.hasSourceBelow(level, pos)) {
            if (be.sourceCooldown-- > 0) return;
            // 速度模块：产出间隔缩短；聚能模块：单次耗电降低
            int interval = Math.max(6, SOURCE_INTERVAL / (1 + be.speedSockets));
            int fePerItem = Math.max(100, SOURCE_FE_PER_ITEM - 100 * be.energySockets);
            be.sourceCooldown = interval;
            if (be.energy.getEnergyStored() < fePerItem) return; // 电不够：等电
            be.energy.extractEnergy(fePerItem, false);
            boolean silkEffective = be.silkTouch || be.silkSockets > 0; // 精准模块：强制精准采集
            // 产出：涌泉按源方块走（兼容其他模组矿石），普通泉源照旧出灵能金原石
            for (ItemStack out : be.produceFromSource(level, pos, silkEffective)) {
                ItemStack rest = be.insertBuffer(out);
                if (!rest.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, rest);
                }
            }
            be.setChanged();
            return;
        }

        // 每 tick 整列扫描（速度模块：扫描列数翻倍），48x48 列，整列从低到高
        LevelChunk center = level.getChunkAt(pos);
        int baseX = center.getPos().x - 1, baseZ = center.getPos().z - 1; // 3x3 区块西北角
        int minY = level.getMinBuildHeight();
        int maxY = Math.min(level.getMaxBuildHeight(), minY + 256);
        int columnsPerTick = SCAN_COLUMNS_PER_TICK * (1 + be.speedSockets);
        int fePerVein = Math.max(200, FE_PER_VEIN - 200 * be.energySockets); // 聚能模块：单块耗电降低
        boolean silkEffective = be.silkTouch || be.silkSockets > 0; // 精准模块：强制精准采集

        for (int i = 0; i < columnsPerTick; i++) {
            int worldX = (baseX << 4) + be.scanX;
            int worldZ = (baseZ << 4) + be.scanZ;

            for (int y = minY; y < maxY; y++) {
                BlockPos target = new BlockPos(worldX, y, worldZ);
                if (level.getBlockState(target).getBlock() instanceof SpiritVeinBlock) {
                    if (be.energy.getEnergyStored() < fePerVein) return; // 电不够：停在当前列等电
                    be.energy.extractEnergy(fePerVein, false);
                    int abundance = level.getBlockState(target).getValue(SpiritVeinBlock.ABUNDANCE);
                    level.removeBlock(target, false);
                    // 精准采集：直接采下灵脉方块本身（保留纯度档位）；否则出原石
                    ItemStack stack;
                    if (silkEffective) {
                        stack = new ItemStack(GoldWorks.SPIRIT_VEIN_ITEM.get());
                        stack.getOrCreateTag().putInt("abundance", abundance);
                        if (abundance == 0) stack.getOrCreateTag().putInt("CustomModelData", 1);
                        else if (abundance == 2) stack.getOrCreateTag().putInt("CustomModelData", 2);
                    } else {
                        int drops = (abundance == 0 ? 1 : abundance == 2 ? 4 : 2) + be.fortuneSockets; // 时运模块：原石 +F
                        stack = new ItemStack(GoldWorks.RAW_SPIRIT_GOLD.get(), drops);
                    }
                    ItemStack rest = be.insertBuffer(stack);
                    if (!rest.isEmpty()) {
                        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, rest);
                    }
                    be.setChanged();
                    break; // 这一列本 tick 采完一块，继续下一列
                }
            }

            // 推进到下一列
            be.scanX++;
            if (be.scanX >= 48) {
                be.scanX = 0;
                be.scanZ = (be.scanZ + 1) % 48;
            }
        }
        be.setChanged();
    }

    /** 结构判定：核心下方 3x3（y-1 层）全是基座；中心位可用灵脉泉源替代；拐角位统计插孔模块 */
    private boolean checkStructure(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        int speed = 0, energyM = 0, fortune = 0, silk = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = below.offset(dx, 0, dz);
                BlockState bs = level.getBlockState(p);
                Block b = bs.getBlock();
                if (b instanceof MachineFrameBlock) {
                    // 拐角位：读取插孔模块计数（同种叠加）
                    if (dx != 0 && dz != 0) {
                        BlockEntity fbe = level.getBlockEntity(p);
                        if (fbe instanceof MachineFrameBlockEntity frame) {
                            switch (MachineFrameBlockEntity.moduleIndexOf(frame.getModule())) {
                                case 1 -> speed++;
                                case 2 -> energyM++;
                                case 3 -> fortune++;
                                case 4 -> silk++;
                            }
                        }
                    }
                    continue;
                }
                if (dx == 0 && dz == 0 && (b == GoldWorks.SPIRIT_SOURCE.get() || b == GoldWorks.SPIRIT_SPRING.get())) continue;
                // 结构非法：清零模块计数
                speedSockets = 0; energySockets = 0; fortuneSockets = 0; silkSockets = 0;
                return false;
            }
        }
        speedSockets = speed;
        energySockets = energyM;
        fortuneSockets = fortune;
        silkSockets = silk;
        return true;
    }

    /** 泉源模式：核心正下方是灵脉泉源或涌泉时，持续产出 */
    private boolean hasSourceBelow(Level level, BlockPos pos) {
        Block below = level.getBlockState(pos.below()).getBlock();
        return below == GoldWorks.SPIRIT_SOURCE.get() || below == GoldWorks.SPIRIT_SPRING.get();
    }

    /**
     * 泉源模式产出：
     * - 普通泉源：灵能金原石（时运 +F）；
     * - 灵脉涌泉：原石按纯度档位（1/2/4）+ 时运；精准产出灵脉方块本身；
     * - 矿石涌泉（兼容其他模组）：普通产出源方块战利品表掉落物，精准产出源方块本身。
     */
    private java.util.List<ItemStack> produceFromSource(Level level, BlockPos pos, boolean silk) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        Block below = level.getBlockState(pos.below()).getBlock();

        if (below == GoldWorks.SPIRIT_SOURCE.get()) {
            out.add(new ItemStack(GoldWorks.RAW_SPIRIT_GOLD.get(), 1 + fortuneSockets));
            return out;
        }

        // 涌泉：读源信息
        if (!(level.getBlockEntity(pos.below()) instanceof com.psionics.blockentity.SpiritSpringBlockEntity spring)) {
            return out;
        }
        if (spring.isVein()) {
            // 灵脉涌泉：纯度档位决定原石数量
            if (silk) {
                ItemStack stack = new ItemStack(GoldWorks.SPIRIT_VEIN_ITEM.get());
                int abundance = spring.getAbundance();
                stack.getOrCreateTag().putInt("abundance", abundance);
                if (abundance == 0) stack.getOrCreateTag().putInt("CustomModelData", 1);
                else if (abundance == 2) stack.getOrCreateTag().putInt("CustomModelData", 2);
                out.add(stack);
            } else {
                int drops = (spring.getAbundance() == 0 ? 1 : spring.getAbundance() == 2 ? 4 : 2) + fortuneSockets;
                out.add(new ItemStack(GoldWorks.RAW_SPIRIT_GOLD.get(), drops));
            }
            return out;
        }
        // 矿石涌泉：源方块状态反查
        net.minecraft.resources.ResourceLocation id =
                net.minecraft.resources.ResourceLocation.tryParse(spring.getSourceId());
        if (id == null) return out;
        Block sourceBlock = ForgeRegistries.BLOCKS.getValue(id);
        if (sourceBlock == null) return out;
        BlockState sourceState = sourceBlock.defaultBlockState();
        if (silk) {
            net.minecraft.world.item.Item item = sourceBlock.asItem();
            if (item != net.minecraft.world.item.Items.AIR) out.add(new ItemStack(item));
            return out;
        }
        // 普通模式：模拟源方块战利品表（空工具挖掘），产出跟源矿走，天然兼容其他模组
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            net.minecraft.world.level.storage.loot.LootParams.Builder paramsBuilder =
                    new net.minecraft.world.level.storage.loot.LootParams.Builder(serverLevel)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                                    net.minecraft.world.phys.Vec3.atCenterOf(pos.below()))
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE,
                                    sourceState)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL,
                                    net.minecraft.world.item.ItemStack.EMPTY);
            out.addAll(sourceState.getDrops(paramsBuilder));
        }
        return out;
    }

    /**
     * 内部入库：绕过 isItemValid（外部管道/漏斗仍插不进），先叠同类槽再放空槽。
     */
    private ItemStack insertBuffer(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        // 先尝试叠加到同类槽
        for (int s = 0; s < items.getSlots(); s++) {
            ItemStack cur = items.getStackInSlot(s);
            if (!cur.isEmpty() && ItemStack.isSameItemSameTags(cur, stack)) {
                int limit = Math.min(stack.getMaxStackSize(), items.getSlotLimit(s));
                int canAdd = limit - cur.getCount();
                if (canAdd > 0) {
                    int moved = Math.min(canAdd, stack.getCount());
                    cur.grow(moved);
                    stack.shrink(moved);
                    if (stack.isEmpty()) return ItemStack.EMPTY;
                }
            }
        }
        // 再放空槽
        for (int s = 0; s < items.getSlots(); s++) {
            if (items.getStackInSlot(s).isEmpty()) {
                items.setStackInSlot(s, stack.copy());
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }

    // ===== 能量 =====
    private class MachineEnergy extends EnergyStorage {
        MachineEnergy() { super(CAPACITY, MAX_RECEIVE, 0); } // 只进不出：开采消耗走内部 extract
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            int removed = Math.min(energy, maxExtract);
            if (!simulate) energy -= removed;
            return removed;
        }
        void setEnergy(int value) { energy = Math.min(capacity, Math.max(0, value)); }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemLazy.cast();
        return super.getCapability(cap, side);
    }

    // ===== NBT =====
    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("ScanX", scanX);
        tag.putInt("ScanZ", scanZ);
        tag.putBoolean("SilkTouch", silkTouch);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        energy.setEnergy(tag.getInt("Energy"));
        scanX = tag.getInt("ScanX");
        scanZ = tag.getInt("ScanZ");
        silkTouch = tag.getBoolean("SilkTouch");
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }

    // ===== 界面数据槽 =====
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goldworks.spirit_harvester_core");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpiritHarvesterMenu(id, inv, this);
    }

    @Override
    public int getCount() { return 3; }

    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> energy.getEnergyStored();
            case 1 -> CAPACITY;
            case 2 -> silkTouch ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        if (index == 0) energy.setEnergy(value);
        else if (index == 2) silkTouch = value != 0;
    }
}

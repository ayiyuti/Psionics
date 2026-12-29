package com.psionics.blockentity;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import com.psionics.GoldWorks;
import com.psionics.menu.GoldFluidTankMenu;
import com.psionics.util.FilterHandlers;
import com.psionics.util.IWrenchConfigurable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 流体储罐：通用储罐，任何流体都能存。
 * 相邻的储罐自动连通成组（机械动力风格）：整组共用一个液量池，容量 = 单罐容量 × 罐数。
 * 组内选位置最低的罐当"主罐"，真正的液体存在主罐里，其他罐的接口都转发到主罐。
 * 桶格分两口：装液口只放空桶（1000 mB 一桶），倒液口只放含液体的桶。两口分开，杜绝同一格装了又倒的死循环。
 */
public class GoldFluidTankBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    public static final int TANK_CAPACITY = 16000; // 单罐容量（mB），16000 = 16 桶

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? stack.is(Items.BUCKET) : FluidUtil.getFluidContained(stack).isPresent();
        }
    };

    private final FluidTank tank = new FluidTank(TANK_CAPACITY);
    private final LazyOptional<IFluidHandler> tankLazy = LazyOptional.of(() -> tank);
    private final LazyOptional<IItemHandler> itemsLazy = LazyOptional.of(() -> items);

    // ===== 成组状态 =====
    private BlockPos controllerPos = null; // null = 自己就是主罐（或未成组）
    private int groupSize = 1;
    private boolean groupDirty = true;    // 首次 tick 时重建分组

    // 扳手按面模式包装的接口（只进 / 只出），包装的是"共享液量池视图"
    private final SharedTankView sharedView = new SharedTankView();
    private final LazyOptional<IFluidHandler> sharedLazy = LazyOptional.of(() -> sharedView);
    private final LazyOptional<IFluidHandler> fluidFillLazy = LazyOptional.of(() -> FilterHandlers.fillOnly(sharedView));
    private final LazyOptional<IFluidHandler> fluidDrainLazy = LazyOptional.of(() -> FilterHandlers.drainOnly(sharedView));
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(items));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(items));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    public GoldFluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.TANK_BE.get(), pos, state);
    }

    // ===== 成组逻辑 =====

    /** 当前生效的液量池：主罐的储罐；没成组就是自己的 */
    private FluidTank activeTank() {
        if (level == null || level.isClientSide) return tank;
        GoldFluidTankBlockEntity c = getControllerBE();
        return c != null ? c.tank : tank;
    }

    /** 找到主罐实体；自己就是主罐时返回自身 */
    public GoldFluidTankBlockEntity getControllerBE() {
        if (controllerPos == null) return isController() ? this : null;
        if (level.getBlockEntity(controllerPos) instanceof GoldFluidTankBlockEntity c) return c;
        return null;
    }

    private boolean isController() {
        return controllerPos == null || controllerPos.equals(worldPosition);
    }

    /** 整组容量（主罐上调用才准确；界面只开主罐所以没问题） */
    public int getGroupCapacity() {
        return TANK_CAPACITY * Math.max(1, groupSize);
    }

    public int getGroupSize() {
        return Math.max(1, groupSize);
    }

    /** 标记分组需要重建（放罐/拆罐/邻块变化时调用） */
    public void markGroupDirty() {
        groupDirty = true;
    }

    /** 重建分组：从自己出发洪泛相邻储罐，兼容液体的连成一组 */
    private void rebuildGroup() {
        if (level == null) return;
        // 1. 洪泛收集连通的储罐
        Set<BlockPos> visited = new HashSet<>();
        List<GoldFluidTankBlockEntity> component = new ArrayList<>();
        List<BlockPos> queue = new ArrayList<>();
        queue.add(worldPosition);
        visited.add(worldPosition);
        while (!queue.isEmpty()) {
            BlockPos p = queue.remove(queue.size() - 1);
            if (!(level.getBlockEntity(p) instanceof GoldFluidTankBlockEntity be)) continue;
            component.add(be);
            for (Direction dir : Direction.values()) {
                BlockPos np = p.relative(dir);
                if (visited.add(np) && level.getBlockEntity(np) instanceof GoldFluidTankBlockEntity) {
                    queue.add(np);
                }
            }
        }
        component.sort(Comparator.comparing(b -> b.worldPosition));

        // 2. 组液体 = 位置最靠前的非空罐的液体；不兼容的罐留在组外（自成一组）
        FluidStack groupFluid = FluidStack.EMPTY;
        for (GoldFluidTankBlockEntity be : component) {
            if (!be.tank.getFluid().isEmpty()) { groupFluid = be.tank.getFluid(); break; }
        }
        List<GoldFluidTankBlockEntity> members = new ArrayList<>();
        for (GoldFluidTankBlockEntity be : component) {
            if (be.tank.getFluid().isEmpty() || be.tank.getFluid().isFluidEqual(groupFluid)) {
                members.add(be);
            } else {
                be.controllerPos = null; // 不兼容，自成一组
                be.groupSize = 1;
                be.tank.setCapacity(TANK_CAPACITY);
                be.setChanged();
            }
        }
        if (members.isEmpty()) return;

        // 3. 位置最低的是主罐
        GoldFluidTankBlockEntity controller = members.get(0);
        for (GoldFluidTankBlockEntity be : members) {
            be.controllerPos = be == controller ? null : controller.worldPosition;
            be.groupSize = members.size();
            be.setChanged();
        }
        controller.tank.setCapacity(TANK_CAPACITY * members.size());

        // 4. 把成员罐里的液体汇入主罐
        for (GoldFluidTankBlockEntity be : members) {
            if (be == controller || be.tank.getFluid().isEmpty()) continue;
            controller.tank.fill(be.tank.getFluid(), IFluidHandler.FluidAction.EXECUTE);
            be.tank.setFluid(FluidStack.EMPTY);
            be.setChanged();
        }
        controller.setChanged();
    }

    /** 拆罐前：如果自己是主罐且有液体，把液体挪给相邻的罐，避免白丢 */
    public void onBroken() {
        if (tank.getFluid().isEmpty()) return;
        for (Direction dir : Direction.values()) {
            if (level != null && level.getBlockEntity(worldPosition.relative(dir)) instanceof GoldFluidTankBlockEntity n) {
                FluidStack moved = tank.drain(tank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
                if (!moved.isEmpty()) n.tank.fill(moved, IFluidHandler.FluidAction.EXECUTE);
                n.markGroupDirty();
                return;
            }
        }
        // 四周都没有罐，液体随罐消失（和单罐时代一致）
    }

    // ===== 共享液量池视图：所有接口调用都转发到主罐 =====
    private class SharedTankView implements IFluidHandler {
        private IFluidHandler inner() { return activeTank(); }

        @Override public int getTanks() { return inner().getTanks(); }
        @Override public FluidStack getFluidInTank(int t) { return inner().getFluidInTank(t); }
        @Override public int getTankCapacity(int t) { return inner().getTankCapacity(t); }
        @Override public boolean isFluidValid(int t, FluidStack s) { return inner().isFluidValid(t, s); }
        @Override public int fill(FluidStack s, FluidAction a) { return inner().fill(s, a); }
        @Override public FluidStack drain(FluidStack s, FluidAction a) { return inner().drain(s, a); }
        @Override public FluidStack drain(int max, FluidAction a) { return inner().drain(max, a); }
    }

    // ===== 原有逻辑 =====

    // 客户端收到的液量（数据槽同步），界面渲染用
    private int syncedFluid = 0;

    /** 界面读取液量：客户端用同步值，服务端用真实储罐 */
    public int getDisplayFluidAmount() {
        return level != null && level.isClientSide ? syncedFluid : activeTank().getFluidAmount();
    }

    /** 桶格两口：0 号装液口（空桶→满桶），1 号倒液口（含液桶→空桶） */
    private void handleBucket() {
        FluidTank pool = activeTank();

        // 装液口：空桶，液量池够一桶（1000 mB）就装满，满桶留在原格
        ItemStack fillSlot = items.getStackInSlot(0);
        if (fillSlot.is(Items.BUCKET) && pool.getFluidAmount() >= FluidType.BUCKET_VOLUME) {
            FluidStack drained = pool.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
            ItemStack filled = FluidUtil.getFilledBucket(drained);
            if (!filled.isEmpty()) {
                items.setStackInSlot(0, filled);
            } else {
                pool.fill(drained, IFluidHandler.FluidAction.EXECUTE); // 装不回去就退还
            }
        }

        // 倒液口：含液体的桶，液量池装得下就倒，倒完变空桶留在原格
        ItemStack drainSlot = items.getStackInSlot(1);
        if (!drainSlot.isEmpty() && FluidUtil.getFluidContained(drainSlot).isPresent()) {
            IFluidHandler bucketHandler = FluidUtil.getFluidHandler(drainSlot).orElse(null);
            if (bucketHandler != null) {
                FluidStack avail = bucketHandler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.SIMULATE);
                if (!avail.isEmpty()) {
                    int accepted = pool.fill(avail, IFluidHandler.FluidAction.SIMULATE);
                    if (accepted > 0) {
                        FluidStack real = bucketHandler.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                        pool.fill(real, IFluidHandler.FluidAction.EXECUTE);
                        if (drainSlot.getCount() == 1) items.setStackInSlot(1, new ItemStack(Items.BUCKET));
                    }
                }
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldFluidTankBlockEntity be) {
        if (be.groupDirty) {
            be.groupDirty = false;
            be.rebuildGroup();
        }
        be.handleBucket();
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public FluidTank getTank() {
        return tank;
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
        int mode = faceMode(side);
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return fluidFillLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return fluidDrainLazy.cast();
            return sharedLazy.cast();
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return itemInsertLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return itemExtractLazy.cast();
            return itemsLazy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        tankLazy.invalidate();
        sharedLazy.invalidate();
        itemsLazy.invalidate();
        itemInsertLazy.invalidate();
        itemExtractLazy.invalidate();
        fluidFillLazy.invalidate();
        fluidDrainLazy.invalidate();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goldworks.fluid_tank");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GoldFluidTankMenu(id, inv, this);
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return index == 0 ? activeTank().getFluidAmount() : 0;
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时写回液量，界面才能显示
        if (index == 0) syncedFluid = value;
    }

    @Override
    public int getCount() {
        return 1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putIntArray("FaceModes", faceModes);
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
        tag.putInt("GroupSize", groupSize);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        // 旧存档的 Items 自带 Size=1，deserializeNBT 会把槽数改回 1；
        // 读完后若不足 2 格，扩到 2 格并保留已读内容，否则读第 2 格会越界崩溃
        if (items.getSlots() < 2) {
            ItemStack first = items.getStackInSlot(0);
            items.setSize(2);
            items.setStackInSlot(0, first);
        }
        tank.readFromNBT(tag.getCompound("Tank"));
        if (tag.contains("FaceModes")) {
            int[] arr = tag.getIntArray("FaceModes");
            for (int i = 0; i < Math.min(6, arr.length); i++) faceModes[i] = arr[i];
        }
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
        groupSize = Math.max(1, tag.getInt("GroupSize"));
        groupDirty = true; // 加载后第一刻重建，保证和邻居一致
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

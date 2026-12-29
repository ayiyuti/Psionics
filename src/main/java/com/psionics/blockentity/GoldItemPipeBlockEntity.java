package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldFluidPipeBlock;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 物品管道：内部有 4 格缓冲（每格最多 16 个）。
 * 每刻：先把缓冲推进相邻设备（优先非管道），缓冲有空间再从相邻设备（仅非管道）拉货。
 * 扳手可按连接面切换：双向 / 抽入 / 抽出 / 关闭，与流体管道一致。
 */
public class GoldItemPipeBlockEntity extends BlockEntity implements IWrenchConfigurable {
    public static final int SLOTS = 4;
    public static final int SLOT_LIMIT = 16;

    protected final ItemStackHandler buffer;
    private final LazyOptional<IItemHandler> lazy;

    // 每个连接面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] connModes = new int[6];

    // 每格缓冲的进入面（Direction.ordinal()，-1 = 无记录）：物品不从来时的面出去，防止相邻双向管道来回倒腾
    private final int[] slotFace = new int[slotCount()];
    // 标记本次是否为管道自身插入（区分机器经接口外部塞入，外部塞入不记进入面）
    private boolean internalInsert = false;

    public GoldItemPipeBlockEntity(BlockPos pos, BlockState state) {
        this(GoldWorks.ITEM_PIPE_BE.get(), pos, state);
    }

    public GoldItemPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.buffer = new ItemStackHandler(slotCount()) {
            @Override
            protected int getStackLimit(int slot, ItemStack stack) {
                return slotLimit();
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                ItemStack rest = super.insertItem(slot, stack, simulate);
                if (!simulate && !internalInsert && rest.getCount() < stack.getCount()) {
                    slotFace[slot] = -1; // 外部塞入的物品没有进入面
                }
                return rest;
            }
        };
        this.lazy = LazyOptional.of(() -> buffer);
    }

    /** 缓冲格数，物品增压泵可加大 */
    protected int slotCount() {
        return SLOTS;
    }

    /** 每格上限，物品增压泵可加大 */
    protected int slotLimit() {
        return SLOT_LIMIT;
    }

    /** 每刻最大搬运组数，后续增压类子类可加大 */
    protected int transfersPerTick() {
        return 1;
    }

    /** 传输是否启用 */
    protected boolean transferEnabled() {
        return true;
    }

    /** 是否放行该物品；物品过滤阀可拦截指定物品 */
    protected boolean allowItem(ItemStack stack) {
        return true;
    }

    private record Neighbor(IItemHandler handler, boolean isPipe, BlockPos pos, int mode, Direction face) {}

    /**
     * 取相邻方块的物品接口：优先方块实体暴露的物品能力（绝大多数模组容器），
     * 没有再兜底包装实现了通用容器接口的方块实体（部分模组容器只实现 Container 不暴露能力）。
     */
    public static IItemHandler resolveHandler(net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        BlockEntity n = level.getBlockEntity(pos);
        if (n == null) return null;
        IItemHandler h = n.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
        if (h != null) return h;
        return n instanceof net.minecraft.world.Container c ? new net.minecraftforge.items.wrapper.InvWrapper(c) : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldItemPipeBlockEntity be) {
        if (!be.transferEnabled()) return;
        List<Neighbor> neighbors = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            int mode = be.faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_NONE) continue; // 扳手关掉的面直接不通
            IItemHandler h = resolveHandler(level, pos.relative(dir), dir.getOpposite());
            if (h == null) continue;
            BlockEntity n = level.getBlockEntity(pos.relative(dir));
            boolean isPipe = n instanceof GoldItemPipeBlockEntity;
            neighbors.add(new Neighbor(h, isPipe, pos.relative(dir), mode, dir));
        }
        if (neighbors.isEmpty()) return;

        // 每轮：先推出（优先非管道设备），没推出去才拉入；增压泵每刻跑多轮
        for (int t = 0; t < be.transfersPerTick(); t++) {
            // ===== 推出：优先推进非管道设备（该面须允许推出）=====
            boolean pushed = false;
            for (Neighbor n : neighbors) {
                if (n.isPipe() || n.mode() == IWrenchConfigurable.MODE_INPUT) continue;
                if (be.pushTo(n, n.face())) { pushed = true; break; }
            }
            // 没有设备收，才推进缓冲为空的相邻管道
            if (!pushed) {
                for (Neighbor n : neighbors) {
                    if (!n.isPipe() || n.mode() == IWrenchConfigurable.MODE_INPUT) continue;
                    BlockEntity nbe = level.getBlockEntity(n.pos());
                    if (nbe instanceof GoldItemPipeBlockEntity pipe && pipe.isEmpty()) {
                        if (be.pushTo(n, n.face())) { pushed = true; break; }
                    }
                }
            }

            // ===== 拉入：本轮没推出且缓冲有空间时，只从非管道设备拉（该面须允许抽入）=====
            if (!pushed && be.hasSpace()) {
                for (Neighbor n : neighbors) {
                    if (n.isPipe() || n.mode() == IWrenchConfigurable.MODE_OUTPUT) continue;
                    if (be.pullFrom(n, n.face())) break;
                }
            }

            if (!pushed && !be.hasSpace()) break; // 缓冲满了也推不出去，没必要继续
        }
    }

    private boolean isEmpty() {
        for (int i = 0; i < buffer.getSlots(); i++) {
            if (!buffer.getStackInSlot(i).isEmpty()) return false;
        }
        return true;
    }

    private boolean hasSpace() {
        for (int i = 0; i < buffer.getSlots(); i++) {
            ItemStack s = buffer.getStackInSlot(i);
            if (s.isEmpty() || s.getCount() < Math.min(SLOT_LIMIT, s.getMaxStackSize())) return true;
        }
        return false;
    }

    /** 从缓冲里取一叠推进对方（face = 朝向对方的连接面），返回是否推成功 */
    private boolean pushTo(Neighbor n, Direction face) {
        GoldItemPipeBlockEntity pipeBE = null;
        if (n.isPipe() && level != null && level.getBlockEntity(n.pos()) instanceof GoldItemPipeBlockEntity p) pipeBE = p;
        for (int i = 0; i < buffer.getSlots(); i++) {
            ItemStack stack = buffer.getStackInSlot(i);
            if (stack.isEmpty() || !allowItem(stack)) continue;
            // 物品不推回它进来的那个面，杜绝相邻双向管道互相倒腾
            if (pipeBE != null && slotFace[i] == face.ordinal()) continue;
            int entryFace = slotFace[i];
            ItemStack moved;
            if (pipeBE != null) {
                // 管道收货需要记录进入面，先取出再交给对方
                moved = buffer.extractItem(i, stack.getCount(), false);
                if (moved.isEmpty()) continue;
            } else {
                ItemStack remainder = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(n.handler(), stack, true);
                int accepted = stack.getCount() - remainder.getCount();
                if (accepted <= 0) continue;
                moved = buffer.extractItem(i, accepted, false);
                if (moved.isEmpty()) continue;
            }
            ItemStack rest = pipeBE != null
                    ? pipeBE.receiveFromPipe(moved, face.getOpposite())
                    : net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(n.handler(), moved, false);
            if (rest.getCount() >= moved.getCount()) {
                insertBuffer(rest, entryFace); // 对方没收，原样收回缓冲
                continue;
            }
            if (!rest.isEmpty()) insertBuffer(rest, entryFace); // 对方突然满了就收回剩余
            if (buffer.getStackInSlot(i).isEmpty()) slotFace[i] = -1;
            return true;
        }
        return false;
    }

    /** 从对方拉一叠进缓冲（face = 朝向对方的连接面），返回是否拉成功 */
    private boolean pullFrom(Neighbor n, Direction face) {
        for (int slot = 0; slot < n.handler().getSlots(); slot++) {
            ItemStack avail = n.handler().extractItem(slot, 1, true);
            if (avail.isEmpty() || !allowItem(avail)) continue;
            if (!canInsert(avail)) continue;
            ItemStack got = n.handler().extractItem(slot, avail.getCount(), false);
            if (!got.isEmpty()) {
                ItemStack rest = insertBuffer(got, face.ordinal()); // 记下进入面，之后不往这面推回
                if (!rest.isEmpty()) net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(n.handler(), rest, false); // 缓冲突然满了就放回去
                return true;
            }
        }
        return false;
    }

    /** 缓冲是否还能塞下该物品（同类未满格或空格） */
    private boolean canInsert(ItemStack stack) {
        for (int i = 0; i < buffer.getSlots(); i++) {
            ItemStack s = buffer.getStackInSlot(i);
            if (s.isEmpty()) return true;
            if (ItemStack.isSameItemSameTags(s, stack) && s.getCount() < Math.min(slotLimit(), s.getMaxStackSize())) return true;
        }
        return false;
    }

    /** 插入自身缓冲并记录物品进入面，返回未塞下的部分 */
    private ItemStack insertBuffer(ItemStack stack, int face) {
        int[] before = new int[buffer.getSlots()];
        for (int i = 0; i < before.length; i++) before[i] = buffer.getStackInSlot(i).getCount();
        internalInsert = true;
        ItemStack rest;
        try {
            rest = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(buffer, stack, false);
        } finally {
            internalInsert = false;
        }
        for (int i = 0; i < before.length; i++) {
            if (buffer.getStackInSlot(i).getCount() > before[i]) slotFace[i] = face;
        }
        return rest;
    }

    /** 相邻管道推来物品（from = 对方所在方向），返回未收下的部分 */
    public ItemStack receiveFromPipe(ItemStack stack, Direction from) {
        int mode = faceMode(from);
        if (mode == IWrenchConfigurable.MODE_OUTPUT || mode == IWrenchConfigurable.MODE_NONE) return stack;
        if (!allowItem(stack)) return stack;
        return insertBuffer(stack, from.ordinal());
    }

    public ItemStackHandler getBuffer() {
        return buffer;
    }

    // ===== 扳手：按连接面切换 双向/抽入/抽出/关闭 =====
    @Override
    public int cycleFaceMode(Direction face) {
        int i = face.ordinal();
        connModes[i] = (connModes[i] + 1) % 4;
        setChanged();
        if (level != null) {
            GoldFluidPipeBlock.refreshFaceState(level, worldPosition, face);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        return connModes[i];
    }

    @Override
    public int faceMode(Direction side) {
        return side == null ? IWrenchConfigurable.MODE_BOTH : connModes[side.ordinal()];
    }

    @Override
    public boolean isFaceConfigurable(Direction face) {
        if (face == null) return false;
        BlockState st = getBlockState();
        if (st.getValue(GoldFluidPipeBlock.propFor(face))) return true;
        // 关闭断开的连接：邻接设备还在就允许重新开启
        return level != null
                && ((GoldFluidPipeBlock) st.getBlock()).connectsTo(level, worldPosition, face);
    }

    @Override
    public Direction pickFace(Direction clicked, Vec3 hitLocation, BlockPos pos) {
        if (clicked != null && isFaceConfigurable(clicked)) return clicked;
        Direction stub = GoldFluidPipeBlock.stubDirection(pos, hitLocation);
        return stub != null ? stub : clicked;
    }

    @Override
    public Component modeName(int mode) {
        String[] names = {"both", "pull", "push", "none"};
        return Component.translatable("mode.goldworks." + names[mode]);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            if (faceMode(side) == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            return lazy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazy.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Buffer", buffer.serializeNBT());
        tag.putIntArray("ConnModes", connModes);
        tag.putIntArray("SlotFaces", slotFace);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.deserializeNBT(tag.getCompound("Buffer"));
        if (tag.contains("ConnModes")) {
            int[] arr = tag.getIntArray("ConnModes");
            for (int i = 0; i < Math.min(6, arr.length); i++) connModes[i] = arr[i];
        }
        if (tag.contains("SlotFaces")) {
            int[] arr = tag.getIntArray("SlotFaces");
            for (int i = 0; i < Math.min(slotFace.length, arr.length); i++) slotFace[i] = arr[i];
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}

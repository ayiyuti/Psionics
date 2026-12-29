package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldFluidPipeBlock;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import java.util.ArrayList;
import java.util.List;

/**
 * 流体管道：内部有 1000 mB 缓冲。
 * 每刻：先把缓冲推进相邻设备（优先非管道），缓冲有空间再从相邻设备（仅非管道）拉液。
 * 扳手可按连接面切换：双向 / 抽入 / 抽出 / 关闭。
 */
public class GoldFluidPipeBlockEntity extends BlockEntity implements IWrenchConfigurable {
    public static final int RATE = 200; // 每刻最大搬运量（mB）

    protected final FluidTank buffer;
    private final LazyOptional<IFluidHandler> lazy;

    // 每个连接面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] connModes = new int[6];

    // 本刻从哪个位置拉的液，推出时跳过它，避免原地倒腾
    private BlockPos lastPullPos = null;

    public GoldFluidPipeBlockEntity(BlockPos pos, BlockState state) {
        this(GoldWorks.PIPE_BE.get(), pos, state);
    }

    /** 子类（阀门/过滤阀/增压泵）用自己的 BE 类型构造 */
    public GoldFluidPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.buffer = new FluidTank(bufferSize());
        this.lazy = LazyOptional.of(() -> buffer);
    }

    /** 缓冲大小，增压泵可加大 */
    protected int bufferSize() {
        return 1000;
    }

    /** 每刻最大搬运量，增压泵可加大 */
    protected int rate() {
        return RATE;
    }

    /** 传输是否启用；阀门关闭时返回 false */
    protected boolean transferEnabled() {
        return true;
    }

    /** 是否放行该液体；过滤阀可拦截指定液体 */
    protected boolean allowFluid(FluidStack stack) {
        return true;
    }

    private record Neighbor(IFluidHandler handler, boolean isPipe, BlockPos pos, int mode) {}

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldFluidPipeBlockEntity be) {
        if (!be.transferEnabled()) return; // 阀门关闭等情况下整段不搬运
        List<Neighbor> neighbors = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            int mode = be.faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_NONE) continue; // 扳手关掉的面直接不通
            BlockEntity n = level.getBlockEntity(pos.relative(dir));
            if (n == null) continue;
            IFluidHandler h = n.getCapability(ForgeCapabilities.FLUID_HANDLER, dir.getOpposite()).orElse(null);
            if (h == null) continue;
            boolean isPipe = n instanceof GoldFluidPipeBlockEntity;
            neighbors.add(new Neighbor(h, isPipe, n.getBlockPos(), mode));
        }
        if (neighbors.isEmpty()) return;

        int rate = be.rate();
        // ===== 推出：优先推进非管道设备（该面须允许推出）=====
        if (be.buffer.getFluidAmount() > 0) {
            boolean pushed = false;
            for (Neighbor n : neighbors) {
                if (n.isPipe() || n.mode() == IWrenchConfigurable.MODE_INPUT) continue;
                if (be.pushTo(be, n, rate)) { pushed = true; break; }
            }
            // 没有设备收，才推进缓冲为空的相邻管道
            if (!pushed) {
                for (Neighbor n : neighbors) {
                    if (!n.isPipe() || n.mode() == IWrenchConfigurable.MODE_INPUT) continue;
                    if (n.pos().equals(be.lastPullPos)) continue; // 不推回来源
                    BlockEntity nbe = level.getBlockEntity(n.pos());
                    if (nbe instanceof GoldFluidPipeBlockEntity pipe && pipe.buffer.getFluidAmount() == 0) {
                        if (be.pushTo(be, n, rate)) break;
                    }
                }
            }
        }

        // ===== 拉入：只从非管道设备拉（该面须允许抽入）=====
        if (be.buffer.getSpace() > 0) {
            for (Neighbor n : neighbors) {
                if (n.isPipe() || n.mode() == IWrenchConfigurable.MODE_OUTPUT) continue;
                FluidStack avail = n.handler().drain(rate, IFluidHandler.FluidAction.SIMULATE);
                if (avail.isEmpty() || !be.allowFluid(avail)) continue;
                int accepted = be.buffer.fill(avail, IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0) continue;
                FluidStack got = n.handler().drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                if (!got.isEmpty()) {
                    be.buffer.fill(got, IFluidHandler.FluidAction.EXECUTE);
                    be.lastPullPos = n.pos();
                }
                break;
            }
        }
    }

    /** 从缓冲里取液体推进对方，返回是否推成功 */
    private boolean pushTo(GoldFluidPipeBlockEntity be, Neighbor n, int rate) {
        FluidStack toPush = be.buffer.drain(rate, IFluidHandler.FluidAction.SIMULATE);
        if (toPush.isEmpty() || !be.allowFluid(toPush)) return false;
        int accepted = n.handler().fill(toPush, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return false;
        FluidStack drained = be.buffer.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return false;
        n.handler().fill(drained, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    public FluidTank getBuffer() {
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
        // 点到的面已连接就直接用；否则看是否点在某根连接短管上（朝机器的面贴在
        // 邻居上点不到，玩家点的是短管的侧面/顶面），按点击坐标反推短管方向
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
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            // 面被关掉时对外不通，防止旁路绕过扳手设置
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
        tag.put("Buffer", buffer.writeToNBT(new CompoundTag()));
        tag.putIntArray("ConnModes", connModes);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.readFromNBT(tag.getCompound("Buffer"));
        if (tag.contains("ConnModes")) {
            int[] arr = tag.getIntArray("ConnModes");
            for (int i = 0; i < Math.min(6, arr.length); i++) connModes[i] = arr[i];
        }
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

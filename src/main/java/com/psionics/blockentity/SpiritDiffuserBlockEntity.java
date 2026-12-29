package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.spirit.SpiritDiffusion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵能扩散核心：往里塞灵能粉，它就缓慢消耗灵能粉、
 * 提升周围 24 格的含灵能量（每秒 1 个粉，每颗撑 5 秒），
 * 消耗的灵能粉在核心里积成灰烬（蹲下空手右键取出），同时冒出灵气光点。
 * 没有界面，右键放入和取出。
 */
public class SpiritDiffuserBlockEntity extends BlockEntity {

    public static final int CAPACITY = 64;
    /** 每消耗 1 个灵能粉持续工作的秒数（tick 数） */
    private static final int TICKS_PER_DUST = 100;

    private int dust = 0;
    private int ash = 0;
    private int countdown = TICKS_PER_DUST;

    public SpiritDiffuserBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.DIFFUSER_BE.get(), pos, state);
    }

    /** 往里放灵能粉，返回实际放入数量 */
    public int insertDust(int count) {
        int added = Math.min(count, CAPACITY - dust);
        if (added > 0) {
            dust += added;
            countdown = TICKS_PER_DUST;
            syncRegistry();
            syncClient();
            setChanged();
        }
        return added;
    }

    /** 取出全部灵能粉 */
    public int takeAll() {
        int out = dust;
        dust = 0;
        syncRegistry();
        syncClient();
        setChanged();
        return out;
    }

    /** 取出全部灰烬 */
    public int takeAllAsh() {
        int out = ash;
        ash = 0;
        syncClient();
        setChanged();
        return out;
    }

    public int getAsh() {
        return ash;
    }

    public int getDust() {
        return dust;
    }

    private void syncRegistry() {
        if (level == null) return;
        if (dust > 0) {
            SpiritDiffusion.register(level, worldPosition);
        } else {
            SpiritDiffusion.unregister(level, worldPosition);
        }
    }

    /** 把灵能粉数量同步到客户端，供渲染器显示 */
    private void syncClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putInt("Dust", dust);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritDiffuserBlockEntity be) {
        if (be.dust <= 0) return;

        // 自愈登记：每秒把工作中的核心重新登记一次，
        // 防止任何情况下登记表丢失导致加成失效（重复登记无副作用）
        if (level.getGameTime() % 20 == 0) {
            SpiritDiffusion.register(level, pos);
        }

        // 灵气光点：核心周围缓缓冒出（服务端推送，客户端无需注册）
        if (level.getGameTime() % 20 == 0) {
            ((ServerLevel) level).sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    1 + level.random.nextInt(2), 0.5, 0.3, 0.5, 0.0);
        }

        // 每 5 秒消耗 1 个灵能粉，烧完在核心里积 1 个灰烬
        if (--be.countdown <= 0) {
            be.countdown = TICKS_PER_DUST;
            be.dust--;
            be.ash++;
            be.syncRegistry();
            be.syncClient();
            be.setChanged();
            if (be.dust == 0) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE,
                        SoundSource.BLOCKS, 0.6F, 0.7F);
            }
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        syncRegistry();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null) SpiritDiffusion.unregister(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) SpiritDiffusion.unregister(level, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Dust", dust);
        tag.putInt("Ash", ash);
        tag.putInt("Countdown", countdown);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        dust = Math.max(0, Math.min(CAPACITY, tag.getInt("Dust")));
        ash = Math.max(0, tag.getInt("Ash"));
        countdown = tag.contains("Countdown") ? tag.getInt("Countdown") : TICKS_PER_DUST;
    }
}

package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 涌泉原胚 BE：记录源方块信息，在扩散核心下方 3x3x1 范围内慢慢演化成涌泉。
 */
public class SpringEmbryoBlockEntity extends BlockEntity {

    /** 演化所需 tick（5 分钟） */
    public static final int EVOLVE_TICKS = 6000;

    private String sourceId = "";
    private boolean isVein = false;
    private int abundance = 0;
    private int evolveProgress = 0;

    public SpringEmbryoBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPRING_EMBRYO_BE.get(), pos, state);
    }

    public String getSourceId() { return sourceId; }
    public boolean isVein() { return isVein; }
    public int getAbundance() { return abundance; }
    /** 演化进度（tick，供 Jade 显示） */
    public int getEvolveProgress() { return evolveProgress; }

    public void setSource(String sourceId, boolean isVein, int abundance) {
        this.sourceId = sourceId;
        this.isVein = isVein;
        this.abundance = abundance;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpringEmbryoBlockEntity be) {
        // 上方一层 3x3 是否有工作中的扩散核心
        boolean inField = false;
        for (int dx = -1; dx <= 1 && !inField; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = pos.offset(dx, 1, dz);
                if (level.getBlockEntity(p) instanceof SpiritDiffuserBlockEntity diffuser
                        && diffuser.getDust() > 0) {
                    inField = true;
                    break;
                }
            }
        }
        if (!inField) return;

        be.evolveProgress++;
        if (be.evolveProgress % 40 == 0 && level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    1, 0.2, 0.2, 0.2, 0.0);
        }
        if (be.evolveProgress >= EVOLVE_TICKS) {
            level.setBlock(pos, GoldWorks.SPIRIT_SPRING.get().defaultBlockState(), 3);
            if (level.getBlockEntity(pos) instanceof SpiritSpringBlockEntity spring) {
                spring.setSource(be.sourceId, be.isVein, be.abundance);
            }
            return;
        }
        be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("SourceId", sourceId);
        tag.putBoolean("IsVein", isVein);
        tag.putInt("Abundance", abundance);
        tag.putInt("EvolveProgress", evolveProgress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        sourceId = tag.getString("SourceId");
        isVein = tag.getBoolean("IsVein");
        abundance = tag.getInt("Abundance");
        evolveProgress = tag.getInt("EvolveProgress");
    }
}

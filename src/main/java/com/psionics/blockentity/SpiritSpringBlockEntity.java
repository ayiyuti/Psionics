package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 涌泉 BE：记录源方块信息，采集井核心压在其上时按源方块产出。
 */
public class SpiritSpringBlockEntity extends BlockEntity {

    private String sourceId = "";
    private boolean isVein = false;
    private int abundance = 0;

    public SpiritSpringBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_SPRING_BE.get(), pos, state);
    }

    public String getSourceId() { return sourceId; }
    public boolean isVein() { return isVein; }
    public int getAbundance() { return abundance; }

    public void setSource(String sourceId, boolean isVein, int abundance) {
        this.sourceId = sourceId;
        this.isVein = isVein;
        this.abundance = abundance;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("SourceId", sourceId);
        tag.putBoolean("IsVein", isVein);
        tag.putInt("Abundance", abundance);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        sourceId = tag.getString("SourceId");
        isVein = tag.getBoolean("IsVein");
        abundance = tag.getInt("Abundance");
    }
}

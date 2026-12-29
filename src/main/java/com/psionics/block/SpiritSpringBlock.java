package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritSpringBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 涌泉：原胚经灵能演化后的成品。
 * 暂时只能放在采集井核心正下方采矿（产出跟源方块走，兼容其他模组矿石），
 * 后续功能待更新。
 */
public class SpiritSpringBlock extends Block implements EntityBlock {

    public SpiritSpringBlock(Properties props) {
        super(props);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritSpringBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return null; // 涌泉自身不 tick，产出逻辑在采集井 BE
    }

    /** 挖掉时把源矿信息写进掉落物品（BlockEntityTag），放回时自动恢复 */
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity be, ItemStack tool) {
        if (be instanceof SpiritSpringBlockEntity spring && !spring.getSourceId().isEmpty()) {
            ItemStack drop = new ItemStack(GoldWorks.SPIRIT_SPRING_ITEM.get());
            CompoundTag beTag = new CompoundTag();
            beTag.putString("SourceId", spring.getSourceId());
            beTag.putBoolean("IsVein", spring.isVein());
            beTag.putInt("Abundance", spring.getAbundance());
            drop.getOrCreateTag().put("BlockEntityTag", beTag);
            popResource(level, pos, drop);
            return;
        }
        super.playerDestroy(level, player, pos, state, be, tool);
    }
}

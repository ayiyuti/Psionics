package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritAggregationTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 灵能聚合台：魔法线专属工作台，没有界面。
 * 手持材料右键放上核心材料，材料摆在附近灵能台座顶面，
 * 配方配齐后自动聚合，产物出现在台面上，空手右键取走。
 */
public class SpiritAggregationTableBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：四条桌腿 + 台面 + 台面金边 + 中央符文座 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 3, 9, 3),
            Block.box(13, 0, 1, 15, 9, 3),
            Block.box(1, 0, 13, 3, 9, 15),
            Block.box(13, 0, 13, 15, 9, 15),
            Block.box(0, 9, 0, 16, 12, 16),
            Block.box(6, 12, 6, 10, 13, 10));

    public SpiritAggregationTableBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpiritAggregationTableBlockEntity table)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide) {
            // 手持灵能权杖：材料配齐时开始聚合（权杖不消耗、不放上台面）
            if (held.getItem() == GoldWorks.SPIRIT_WAND.get()) {
                player.displayClientMessage(table.tryStart(), true);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.5F);
                return InteractionResult.CONSUME;
            }
            // 手持物品：放上核心材料（已有则交换）
            if (!held.isEmpty()) {
                ItemStack old = table.getCore();
                ItemStack put = held.copy();
                put.setCount(1);
                table.setCore(put);
                held.shrink(1);
                if (!old.isEmpty()) {
                    if (!player.getInventory().add(old)) {
                        level.addFreshEntity(new ItemEntity(level,
                                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, old));
                    }
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
                player.displayClientMessage(table.checkRecipeHint(), true);
                return InteractionResult.CONSUME;
            }
            // 空手：取回台面上的物品（产物或核心）
            if (!table.getCore().isEmpty()) {
                ItemStack taken = table.getCore();
                table.setCore(ItemStack.EMPTY);
                if (!player.getInventory().add(taken)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, taken));
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.8F);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.literal(
                    "手持核心材料右键放上来，其余材料摆在附近灵能台座顶面；用灵能权杖右键或红石信号开始聚合"), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    /** 红石信号变化：信号上升沿时开始聚合 */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpiritAggregationTableBlockEntity table) {
            table.checkRedstone(level, pos);
        }
    }

    /** 拆掉聚合台时，台面上的物品掉出来 */
    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (oldState.is(this) && !newState.is(this)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SpiritAggregationTableBlockEntity table && !table.getCore().isEmpty()) {
                level.addFreshEntity(new ItemEntity(level,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, table.getCore()));
            }
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritAggregationTableBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_AGGREGATION_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritAggregationTableBlockEntity>) SpiritAggregationTableBlockEntity::serverTick
                : null;
    }
}

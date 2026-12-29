package com.psionics.block;

import com.psionics.blockentity.EssenceCopierBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 精魄复制阵：放入精魄模板，用灵能球术式弹命中充能，攒满复制出相同精魄。
 * 手持精魄右键放入；空手右键看进度；潜行空手右键取回模板。
 */
public class EssenceCopierBlock extends Block implements EntityBlock {

    /** 是否已放入精魄模板：放入后顶部悬浮一颗精魄，玩家一眼能看出放没放进去 */
    public static final BooleanProperty HAS_TEMPLATE = BooleanProperty.create("has_template");

    /** 碰撞箱与模型一致：底座 + 金边 + 机身 + 金环 + 顶部晶体 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 4, 2, 14, 13, 14),
            Block.box(5, 13, 5, 11, 16, 11));

    public EssenceCopierBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(HAS_TEMPLATE, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_TEMPLATE);
    }

    /** 同步方块状态上的模板标记（放入/取回后调用） */
    public static void updateTemplateFlag(Level level, BlockPos pos, BlockState state, boolean has) {
        if (state.getValue(HAS_TEMPLATE) != has) {
            level.setBlock(pos, state.setValue(HAS_TEMPLATE, has), 3);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EssenceCopierBlockEntity copier)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);

        // 潜行空手：取回模板
        if (player.isShiftKeyDown() && held.isEmpty()) {
            if (!copier.getTemplate().isEmpty() && !level.isClientSide()) {
                ItemStack out = copier.takeTemplate();
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
                EssenceCopierBlock.updateTemplateFlag(level, pos, state, false);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK,
                        SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.translatable("msg.goldworks.copier_taken"), false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 手持精魄：放入模板（本模组精魄照旧；装了灵灾 Malum 时其精魄也能放）
        if (EssenceCopierBlockEntity.isValidTemplate(held)) {
            if (!level.isClientSide()) {
                if (copier.setTemplate(held)) {
                    held.shrink(1);
                    EssenceCopierBlock.updateTemplateFlag(level, pos, state, true);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE,
                            SoundSource.BLOCKS, 0.8F, 1.2F);
                    player.displayClientMessage(Component.translatable("msg.goldworks.copier_stored"), false);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.copier_occupied"), false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 空手：看进度
        if (held.isEmpty()) {
            if (!level.isClientSide()) {
                if (copier.hasTemplate()) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.copier_progress",
                            copier.getCharge(), EssenceCopierBlockEntity.CAPACITY), false);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.copier_empty")
                            .withStyle(ChatFormatting.GRAY), false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssenceCopierBlockEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        // 拆掉复制阵时把里面的精魄模板吐出来，别让玩家的精魄凭空消失
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof EssenceCopierBlockEntity copier
                && !copier.getTemplate().isEmpty()) {
            var drop = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, copier.getTemplate());
            level.addFreshEntity(drop);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}

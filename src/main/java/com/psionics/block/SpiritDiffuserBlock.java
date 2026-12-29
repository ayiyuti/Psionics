package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritDiffuserBlockEntity;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 灵能扩散核心：魔法装置，没有界面。
 * 手持灵能粉右键放入（最多 64 个），空手右键取出；
 * 装了灵能粉就持续工作，提升周围 24 格的含灵能量，
 * 并冒出灵气光点。
 */
public class SpiritDiffuserBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：y 6-10 的环形框架（中间镂空） */
    public static final net.minecraft.world.phys.shapes.VoxelShape SHAPE =
            net.minecraft.world.phys.shapes.Shapes.or(
                    Block.box(0, 6, 0, 16, 10, 4),
                    Block.box(0, 6, 12, 16, 10, 16),
                    Block.box(0, 6, 4, 4, 10, 12),
                    Block.box(12, 6, 4, 16, 10, 12));

    public SpiritDiffuserBlock(Properties props) {
        super(props);
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                                               BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                                                        BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpiritDiffuserBlockEntity diffuser)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        boolean isDust = held.getItem() == GoldWorks.SPIRIT_DUST.get();

        if (!level.isClientSide) {
            // 蹲下空手右键：取出积攒的灰烬
            if (held.isEmpty() && player.isShiftKeyDown()) {
                int ashCount = diffuser.getAsh();
                if (ashCount > 0) {
                    int out = diffuser.takeAllAsh();
                    ItemStack stack = new ItemStack(GoldWorks.ASH.get(), out);
                    if (!player.getInventory().add(stack)) {
                        level.addFreshEntity(new ItemEntity(level,
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
                    }
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.BLOCKS, 0.8F, 0.8F);
                    player.displayClientMessage(Component.literal("取出了 " + out + " 个灰烬"), true);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.literal("核心里还没有灰烬"), true);
                return InteractionResult.CONSUME;
            }
            if (isDust) {
                int added = diffuser.insertDust(held.getCount());
                if (added > 0) {
                    held.shrink(added);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.BLOCKS, 0.8F, 1.2F);
                    player.displayClientMessage(Component.literal(
                            "灵能粉: " + diffuser.getDust() + " / " + SpiritDiffuserBlockEntity.CAPACITY
                                    + " · 灰烬: " + diffuser.getAsh() + " · 开始扩散"), true);
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.literal(
                        "灵能粉已满: " + diffuser.getDust() + " / " + SpiritDiffuserBlockEntity.CAPACITY), true);
                return InteractionResult.CONSUME;
            }
            if (diffuser.getDust() > 0) {
                int out = diffuser.takeAll();
                ItemStack stack = new ItemStack(GoldWorks.SPIRIT_DUST.get(), out);
                if (!player.getInventory().add(stack)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS, 0.8F, 0.8F);
                player.displayClientMessage(Component.literal("取出了 " + out + " 个灵能粉"), true);
                return InteractionResult.CONSUME;
            }
            if (diffuser.getAsh() > 0) {
                player.displayClientMessage(Component.literal(
                        "灵能粉用完了，核心里还积着 " + diffuser.getAsh() + " 个灰烬（蹲下空手右键取出）"), true);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.literal("里面是空的，拿灵能粉右键放进来"), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * 拆掉方块时，把里面的灵能粉和灰烬全部掉落出来。
     */
    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (oldState.is(this) && !newState.is(this)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SpiritDiffuserBlockEntity diffuser) {
                if (diffuser.getDust() > 0) {
                    ItemStack stack = new ItemStack(GoldWorks.SPIRIT_DUST.get(), diffuser.getDust());
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
                }
                if (diffuser.getAsh() > 0) {
                    ItemStack stack = new ItemStack(GoldWorks.ASH.get(), diffuser.getAsh());
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
                }
            }
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritDiffuserBlockEntity(pos, state);
    }

    /**
     * 静态模型不画：整圈石砖环由渲染器带着旋转画出来，
     * 不隐藏的话会跟旋转模型叠在一起。
     */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.DIFFUSER_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritDiffuserBlockEntity>) SpiritDiffuserBlockEntity::serverTick
                : null;
    }
}

package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.PotionInfuserBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 药剂灌注器：玻璃瓶 + 灵能 → 灵能魔药，模组内量产灵能魔药的机器。
 * 手持玻璃瓶右键塞瓶；空手右键看进度；潜行空手右键取走成品。
 * 灵能靠灵能球术式弹命中充入（和精魄复制阵同一套），漏斗/管道也能塞瓶取药。
 */
public class PotionInfuserBlock extends Block implements EntityBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** 碰撞箱与模型一致：底座 + 金边 + 机身 + 金环 + 顶部晶体 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(2, 4, 2, 14, 13, 14),
            Block.box(5, 13, 5, 11, 16, 11));

    public PotionInfuserBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PotionInfuserBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.POTION_INFUSER_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<PotionInfuserBlockEntity>) PotionInfuserBlockEntity::serverTick
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PotionInfuserBlockEntity infuser)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);

        // 潜行空手：取走成品
        if (player.isShiftKeyDown() && held.isEmpty()) {
            if (!infuser.getOutput().isEmpty() && !level.isClientSide()) {
                ItemStack out = infuser.takeOutput();
                if (!player.getInventory().add(out)) {
                    player.drop(out, false);
                }
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK,
                        SoundSource.BLOCKS, 0.8F, 1.0F);
                player.displayClientMessage(Component.translatable("msg.goldworks.infuser_taken"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 手持玻璃瓶：塞入
        if (held.getItem() == Items.GLASS_BOTTLE) {
            if (!level.isClientSide()) {
                if (infuser.insertBottle(held)) {
                    held.shrink(1);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE,
                            SoundSource.BLOCKS, 0.8F, 1.2F);
                    player.displayClientMessage(Component.translatable("msg.goldworks.infuser_stored"), true);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.infuser_full")
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 空手：看状态
        if (held.isEmpty()) {
            if (!level.isClientSide()) {
                if (!infuser.isPotionAvailable()) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.infuser_no_potion")
                            .withStyle(ChatFormatting.GRAY), false);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.infuser_progress",
                            infuser.getCharge(), PotionInfuserBlockEntity.CAPACITY,
                            infuser.getProgress(), PotionInfuserBlockEntity.CRAFT_TIME), false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof PotionInfuserBlockEntity be) {
                be.dropContents(level, pos);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}

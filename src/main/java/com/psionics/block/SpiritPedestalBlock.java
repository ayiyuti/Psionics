package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritPedestalBlockEntity;
import com.psionics.item.SpiritSlateItem;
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

/**
 * 灵能台座：魔法装置，没有界面。
 * 手持灵能石板右键放上台座开始充能，空手右键取下；
 * 灵能权杖右键切换充能模式（消耗石板能量抬升环境灵气），
 * 灵能高度调整器右键调整展示物高度，
 * 通入红石信号也能开启充能模式。
 */
public class SpiritPedestalBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：底座 + 金边 + 柱身 + 顶盖 + 顶盖金边 */
    public static final net.minecraft.world.phys.shapes.VoxelShape SHAPE =
            net.minecraft.world.phys.shapes.Shapes.or(
                    Block.box(0, 0, 0, 16, 3, 16),
                    Block.box(1, 3, 1, 15, 4, 15),
                    Block.box(4, 4, 4, 12, 12, 12),
                    Block.box(2, 12, 2, 14, 15, 14),
                    Block.box(3, 15, 3, 13, 16, 13));

    public SpiritPedestalBlock(Properties props) {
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
        if (!(be instanceof SpiritPedestalBlockEntity pedestal)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        boolean isSlate = held.getItem() == GoldWorks.SPIRIT_SLATE.get();
        boolean isWand = held.getItem() == GoldWorks.SPIRIT_WAND.get();
        boolean isAdjuster = held.getItem() == GoldWorks.SPIRIT_HEIGHT_ADJUSTER.get();

        if (!level.isClientSide) {
            if (isWand) {
                int mode = com.psionics.item.SpiritWandItem.getMode(held);
                // 设备连接模式：右键台座 = 开始连接（选定台座，之后右键注入石板完成连接）
                if (mode == com.psionics.item.SpiritWandItem.MODE_LINK) {
                    com.psionics.item.SpiritWandItem.setBindTarget(held, pos);
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.BLOCKS, 0.8F, 1.6F);
                    player.displayClientMessage(Component.literal(String.format(
                            "开始连接：已选定台座（%d,%d,%d）",
                            pos.getX(), pos.getY(), pos.getZ())), true);
                    return InteractionResult.CONSUME;
                }
                // 装置状态模式：右键台座切换充能模式
                if (mode == com.psionics.item.SpiritWandItem.MODE_DEVICE) {
                    boolean on = pedestal.toggleBoost();
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.BLOCKS, 0.8F, on ? 1.4F : 0.7F);
                    player.displayClientMessage(Component.literal(
                            on ? "充能模式：开（消耗石板能量抬升灵能，可突破 100）" : "充能模式：关"), true);
                    return InteractionResult.CONSUME;
                }
                // 发射模式：提示先切模式
                player.displayClientMessage(Component.literal(
                        "长按 R 呼出权杖轮盘，切到「装置状态更换」或「设备连接」后再右键装置"), true);
                return InteractionResult.CONSUME;
            }
            // 灵能高度调整器右键：循环调整展示物高度
            if (isAdjuster) {
                float h = pedestal.cycleDisplayHeight();
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS, 0.6F, 1.6F);
                player.displayClientMessage(Component.literal(
                        String.format("展示高度：%.2f 格", h - 1)), true);
                return InteractionResult.CONSUME;
            }
            // 放石板
            if (isSlate) {
                if (!pedestal.getSlate().isEmpty()) {
                    player.displayClientMessage(Component.literal("台座上已经有石板了，空手右键取下"), true);
                    return InteractionResult.CONSUME;
                }
                ItemStack one = held.copy();
                one.setCount(1);
                pedestal.setSlate(one);
                held.shrink(1);
                level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                player.displayClientMessage(Component.literal(
                        "石板开始充能（当前环境灵能 " + pedestal.effectiveAmbient() + "）"), true);
                return InteractionResult.CONSUME;
            }
            // 展示台：手持其他物品右键放上去展示，已有展示物则交换
            if (!held.isEmpty()) {
                ItemStack shown = pedestal.getDisplay();
                ItemStack put = held.copy();
                put.setCount(1);
                pedestal.setDisplay(put);
                held.shrink(1);
                if (!shown.isEmpty()) {
                    if (!player.getInventory().add(shown)) {
                        level.addFreshEntity(new ItemEntity(level,
                                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, shown));
                    }
                }
                level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
                return InteractionResult.CONSUME;
            }
            // 空手：优先取回展示物，再取石板
            if (!pedestal.getDisplay().isEmpty()) {
                ItemStack shown = pedestal.getDisplay();
                pedestal.setDisplay(ItemStack.EMPTY);
                if (!player.getInventory().add(shown)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, shown));
                }
                level.playSound(null, pos, SoundEvents.ARMOR_STAND_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F);
                return InteractionResult.CONSUME;
            }
            // 取石板
            if (!pedestal.getSlate().isEmpty()) {
                ItemStack slate = pedestal.getSlate();
                pedestal.setSlate(ItemStack.EMPTY);
                if (!player.getInventory().add(slate)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, slate));
                }
                level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.8F, 0.9F);
                player.displayClientMessage(Component.literal(
                        "取下石板（灵能 " + SpiritSlateItem.getCharge(slate) + " / "
                                + SpiritPedestalBlockEntity.SLATE_CAPACITY + "）"), true);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.literal("拿灵能石板右键放上来"), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    /** 拆掉台座时，石板和展示物掉出来 */
    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (oldState.is(this) && !newState.is(this)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SpiritPedestalBlockEntity pedestal) {
                if (!pedestal.getSlate().isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pedestal.getSlate()));
                }
                if (!pedestal.getDisplay().isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, pedestal.getDisplay()));
                }
            }
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritPedestalBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_PEDESTAL_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritPedestalBlockEntity>) SpiritPedestalBlockEntity::serverTick
                : null;
    }
}

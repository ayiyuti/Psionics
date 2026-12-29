package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritArcaBlockEntity;
import com.psionics.compat.GoetySoulCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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

import javax.annotation.Nullable;

/**
 * 灵能方舟：与诡厄巫法联动的灵魂方舟（简化便宜版），没有界面。
 * - 放置时绑定拥有者并激活其灵魂网络（镜像原版方舟，但不设复活点——没有复活能量）。
 * - 内部灵魂能量存储 50000；灵能汇聚器和灵能球术式可以往里充能。
 * - 拥有者右键把存储的灵魂能量转进自己的灵魂网络；拥有者在附近时被动缓慢供给。
 */
public class SpiritArcaBlock extends Block implements EntityBlock {

    /** 碰撞箱与模型一致：底座 + 壶足 + 壶身 + 晶环 + 壶肩 + 口沿 */
    public static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 2, 15),
            Block.box(3, 2, 3, 13, 4, 13),
            Block.box(2, 4, 2, 14, 12, 14),
            Block.box(3, 12, 3, 13, 14, 13),
            Block.box(2, 14, 2, 14, 16, 14));

    public SpiritArcaBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                        BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** 放置时绑定拥有者并激活其灵魂网络（镜像原版方舟，但不设复活点） */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack ignored) {
        if (level.isClientSide || !(placer instanceof Player player)) return;
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpiritArcaBlockEntity arca)) return;
        arca.setOwner(player.getUUID());
        boolean bound = level instanceof ServerLevel serverLevel
                && GoetySoulCompat.bindArca(serverLevel, player, pos);
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 0.8F, 0.7F);
        player.displayClientMessage(Component.literal(bound
                ? "灵能方舟已绑定为你所有，灵魂网络已激活（无复活功能）"
                : "灵能方舟已绑定为你所有（未检测到诡厄巫法，灵魂网络未激活）"), false);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpiritArcaBlockEntity arca)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            boolean isOwner = arca.getOwnerUUID() != null
                    && arca.getOwnerUUID().equals(player.getUUID());
            if (isOwner && arca.getSouls() > 0) {
                // 拥有者右键：把存储的灵魂能量转进自己的灵魂网络
                int moved = GoetySoulCompat.addPlayerSouls(player, arca.getSouls());
                if (moved > 0) {
                    arca.drainSouls(moved);
                    level.playSound(null, pos, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 0.8F, 1.0F);
                    player.displayClientMessage(Component.literal(String.format(
                            "已转入 %d 点灵魂能量（方舟剩余 %d / %d）",
                            moved, arca.getSouls(), SpiritArcaBlockEntity.CAPACITY)), true);
                } else {
                    player.displayClientMessage(Component.literal("灵魂能量库已满，装不进去了"), true);
                }
                return InteractionResult.CONSUME;
            }
            if (isOwner) {
                player.displayClientMessage(Component.literal(String.format(
                        "方舟是空的（容量 %d）。用灵能汇聚器或灵能球术式往里充能",
                        SpiritArcaBlockEntity.CAPACITY)), true);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.literal(String.format(
                    "灵能方舟（拥有者绑定）灵魂能量 %d / %d",
                    arca.getSouls(), SpiritArcaBlockEntity.CAPACITY)), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    /** 拆掉方舟时，如果拥有者指针指向这个方块，关闭其灵魂网络 */
    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (oldState.is(this) && !newState.is(this)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SpiritArcaBlockEntity arca && arca.getOwnerUUID() != null) {
                Player owner = arca.getOwnerPlayer();
                if (owner != null) {
                    GoetySoulCompat.unbindArca(owner, pos);
                }
            }
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritArcaBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_ARCA_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritArcaBlockEntity>) SpiritArcaBlockEntity::serverTick
                : null;
    }
}

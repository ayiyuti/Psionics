package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritBookshelfBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 灵能书架：魔法装置，没有界面容器。
 * 放在附魔台旁为神化（Apotheosis）附魔台提供属性，属性由当前预设决定；
 * 空手或权杖「装置状态更换」模式右键呼出预设轮盘，指哪点哪一步切换（切换扣灵能），
 * 潜行右键查看状态。灵能球命中可给内置缓冲充能；灵能耗尽属性回落到均衡档。
 */
public class SpiritBookshelfBlock extends Block implements EntityBlock,
        dev.shadowsoffire.apotheosis.ench.api.IEnchantingBlock {

    public SpiritBookshelfBlock(Properties props) {
        super(props);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritBookshelfBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_BOOKSHELF_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritBookshelfBlockEntity>) SpiritBookshelfBlockEntity::serverTick
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpiritBookshelfBlockEntity shelf)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        boolean isWand = held.getItem() == GoldWorks.SPIRIT_WAND.get();
        boolean wandDevice = isWand
                && com.psionics.item.SpiritWandItem.getMode(held) == com.psionics.item.SpiritWandItem.MODE_DEVICE;

        if (level.isClientSide) {
            // 客户端：空手或权杖「装置状态更换」模式右键 → 呼出预设轮盘（潜行查看状态走服务端）
            if ((held.isEmpty() || wandDevice) && !player.isShiftKeyDown()) {
                com.psionics.client.BookshelfWheelOpener.open(pos);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        // 服务端
        if (isWand && !wandDevice) {
            player.displayClientMessage(Component.literal(
                    "长按 R 呼出权杖轮盘，切到「装置状态更换」后再右键书架"), true);
            return InteractionResult.CONSUME;
        }
        if ((held.isEmpty() || wandDevice) && player.isShiftKeyDown()) {
            // 潜行右键：查看当前预设与灵能
            SpiritBookshelfBlockEntity.Preset p = shelf.effectivePreset();
            player.displayClientMessage(Component.literal(String.format(
                    "当前预设：%s%s（灵能 %d/%d）",
                    p.name(),
                    shelf.getEnergy() <= 0 && shelf.getPreset() != 0 ? "，灵能耗尽暂以均衡档生效" : "",
                    shelf.getEnergy(), SpiritBookshelfBlockEntity.CAPACITY)), true);
            return InteractionResult.CONSUME;
        }
        // 非潜行的空手/权杖装置模式右键：客户端已开轮盘，服务端只确认
        if (held.isEmpty() || wandDevice) {
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    // ===== 神化附魔属性：按当前预设与灵能状态动态提供 =====

    /** 位阶（附魔等级）：走原版附魔能力通道，原版附魔台也能吃到 */
    @Override
    public float getEnchantPowerBonus(BlockState state, LevelReader level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().eterna();
        }
        return 0;
    }

    @Override
    public float getMaxEnchantingPower(BlockState state, LevelReader world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().maxEterna();
        }
        return 0;
    }

    @Override
    public float getQuantaBonus(BlockState state, LevelReader world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().quanta();
        }
        return 0;
    }

    @Override
    public float getArcanaBonus(BlockState state, LevelReader world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().arcana();
        }
        return 0;
    }

    @Override
    public float getQuantaRectification(BlockState state, LevelReader world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().rectification();
        }
        return 0;
    }

    @Override
    public int getBonusClues(BlockState state, LevelReader world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            return shelf.effectivePreset().clues();
        }
        return 0;
    }
}

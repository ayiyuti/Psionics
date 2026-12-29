package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritBeaconBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * 灵能信标：放入精魄当燃料，给周围 16 格内的玩家持续提供
 * 生命恢复 I + 急迫 I。手持精魄右键补充，空手右键看剩余时间。
 */
public class SpiritBeaconBlock extends BaseEntityBlock {

    public SpiritBeaconBlock(Properties props) {
        super(props);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.SPIRIT_BEACON_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<SpiritBeaconBlockEntity>) SpiritBeaconBlockEntity::serverTick
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpiritBeaconBlockEntity beacon)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);

        // 手持精魄：补充燃料（普通精魄 5 分钟，灵灾精魄 15 分钟）
        if (beacon.addFuel(held)) {
            if (!level.isClientSide()) {
                held.shrink(1);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE,
                        SoundSource.BLOCKS, 0.8F, 1.2F);
                player.displayClientMessage(Component.translatable("msg.goldworks.beacon_fueled",
                        beacon.getFuel() / 1200), false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 空手：查看剩余燃料时间
        if (held.isEmpty()) {
            if (!level.isClientSide()) {
                if (beacon.getFuel() > 0) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.beacon_time",
                            beacon.getFuel() / 1200), false);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.beacon_empty")
                            .withStyle(ChatFormatting.GRAY), false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return InteractionResult.PASS;
    }
}

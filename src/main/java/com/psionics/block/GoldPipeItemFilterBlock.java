package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldItemPipeBlockEntity;
import com.psionics.blockentity.GoldPipeItemFilterBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 物品过滤阀：拿物品右键设定只放行的物品（不消耗），空手查看，潜行空手清除。
 */
public class GoldPipeItemFilterBlock extends GoldItemPipeBlock {

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public GoldPipeItemFilterBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.computeIfAbsent(state, s -> buildShape(s, 4));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldPipeItemFilterBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof GoldPipeItemFilterBlockEntity filter)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (!held.isEmpty()) {
                // 拿任意物品右键：设定过滤（不消耗）
                filter.setFilter(held);
                player.displayClientMessage(Component.translatable("msg.goldworks.item_filter_set",
                        held.getHoverName()), true);
            } else if (player.isShiftKeyDown()) {
                // 潜行空手：清除过滤
                filter.setFilter(ItemStack.EMPTY);
                player.displayClientMessage(Component.translatable("msg.goldworks.item_filter_cleared"), true);
            } else {
                // 空手：查看当前过滤
                Component name = filter.filterName();
                if (name == null) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.item_filter_none")
                            .withStyle(ChatFormatting.GRAY), true);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.item_filter_current", name), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.ITEM_FILTER_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldPipeItemFilterBlockEntity>) GoldItemPipeBlockEntity::serverTick
                : null;
    }
}

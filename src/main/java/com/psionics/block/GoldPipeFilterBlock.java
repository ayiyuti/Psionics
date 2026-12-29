package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.blockentity.GoldFluidPipeBlockEntity;
import com.psionics.blockentity.GoldPipeFilterBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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
 * 管道过滤阀：拿液体桶右键设定只放行的液体，空桶清除，空手查看当前过滤。
 */
public class GoldPipeFilterBlock extends GoldFluidPipeBlock {

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public GoldPipeFilterBlock(Properties props) {
        super(props);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.computeIfAbsent(state, s -> buildShape(s, 4));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GoldPipeFilterBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof GoldPipeFilterBlockEntity filter)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (held.getItem() instanceof net.minecraft.world.item.BucketItem bucket) {
                // 桶：空桶清除过滤，带液体的桶设定过滤
                var fluid = bucket.getFluid();
                if (fluid != net.minecraft.world.level.material.Fluids.EMPTY) {
                    filter.setFilter(net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fluid).toString());
                    player.displayClientMessage(Component.translatable("msg.goldworks.filter_set",
                            fluid.getFluidType().getDescription()), true);
                } else {
                    filter.setFilter("");
                    player.displayClientMessage(Component.translatable("msg.goldworks.filter_cleared"), true);
                }
            } else {
                // 空手或其他物品：查看当前过滤
                Component name = filter.filterName();
                if (name == null) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.filter_none")
                            .withStyle(ChatFormatting.GRAY), true);
                } else {
                    player.displayClientMessage(Component.translatable("msg.goldworks.filter_current", name), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return type == GoldWorks.FILTER_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<GoldPipeFilterBlockEntity>) GoldFluidPipeBlockEntity::serverTick
                : null;
    }
}

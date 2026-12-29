package com.psionics.block;

import com.psionics.GoldWorks;
import com.psionics.world.DungeonChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 下层传送阵：上下层互访的免费入口（替代旧的穿层竖井梯子）。
 * 上层区域（Z < LOWER_REGION_Z）约 30% 的大厅有传送阵，右键传送到同一单元的下层横移区域；
 * 下层横移区域每个大厅都有回程传送阵，右键送回上层同一单元，不会被困住。
 */
public class DungeonPadBlock extends Block {

    public DungeonPadBlock(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        int cell = DungeonChunkGenerator.CELL;
        int cx = Math.floorDiv(pos.getX(), cell);
        boolean inLowerRegion = pos.getZ() >= DungeonChunkGenerator.LOWER_REGION_Z;
        int landX = cx * cell;
        int landZ;
        int landY;
        if (inLowerRegion) {
            // 下层 → 回上层同一单元
            int czCell = Math.floorDiv(pos.getZ(), cell) - DungeonChunkGenerator.LOWER_CELL_SHIFT;
            landZ = czCell * cell + 2;
            landY = DungeonChunkGenerator.FLOOR_Y + 1;
        } else {
            // 上层 → 传送到同一单元的下层横移区域
            int czCell = Math.floorDiv(pos.getZ(), cell);
            landZ = czCell * cell + DungeonChunkGenerator.LOWER_REGION_Z + 2;
            landY = DungeonChunkGenerator.FLOOR_Y_L1 + 1;
        }

        // 保证落点安全：脚下有地板，身体两格为空气
        BlockPos floorPos = new BlockPos(landX, landY - 1, landZ);
        if (level.getBlockState(floorPos).isAir()) {
            level.setBlock(floorPos, (inLowerRegion
                    ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_BRICKS).defaultBlockState(), 2);
        }
        level.removeBlock(new BlockPos(landX, landY, landZ), false);
        level.removeBlock(new BlockPos(landX, landY + 1, landZ), false);

        level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.teleportTo(landX + 0.5, landY, landZ + 0.5);
        serverLevel.playSound(null, new BlockPos(landX, landY, landZ),
                SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.sendSystemMessage(Component.translatable("message.goldworks.dungeon_pad_tp"));
        return InteractionResult.CONSUME;
    }
}

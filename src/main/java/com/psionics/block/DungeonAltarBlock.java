package com.psionics.block;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 下层祭坛：上层大厅里的付费机关。玩家手持金币右键祭坛，
 * 消耗 8 枚金币后被传送到同一单元的下层横移区域。
 * 免费的下层入口是下层传送阵（dungeon_pad），祭坛是花金币的捷径。
 */
public class DungeonAltarBlock extends Block {

    private static final int COST = 8;

    public DungeonAltarBlock(Properties props) {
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

        // 统计背包里的金币
        int total = 0;
        var inv = player.getInventory();
        for (ItemStack s : inv.items) {
            if (!s.isEmpty() && s.is(GoldWorks.GOLD_COIN.get())) {
                total += s.getCount();
            }
        }
        for (ItemStack s : inv.offhand) {
            if (!s.isEmpty() && s.is(GoldWorks.GOLD_COIN.get())) {
                total += s.getCount();
            }
        }
        if (total < COST) {
            player.sendSystemMessage(Component.translatable("message.goldworks.dungeon_altar_need", COST));
            return InteractionResult.CONSUME;
        }

        // 消耗 8 枚金币
        int remaining = COST;
        for (int i = 0; i < inv.items.size() && remaining > 0; i++) {
            ItemStack s = inv.items.get(i);
            if (!s.isEmpty() && s.is(GoldWorks.GOLD_COIN.get())) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        for (int i = 0; i < inv.offhand.size() && remaining > 0; i++) {
            ItemStack s = inv.offhand.get(i);
            if (!s.isEmpty() && s.is(GoldWorks.GOLD_COIN.get())) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }

        // 传送到同一单元的下层横移区域：大厅中心偏南 2 格，清出安全落点
        int cx = Math.floorDiv(pos.getX(), com.psionics.world.DungeonChunkGenerator.CELL);
        int czCell = Math.floorDiv(pos.getZ(), com.psionics.world.DungeonChunkGenerator.CELL);
        int landX = cx * com.psionics.world.DungeonChunkGenerator.CELL;
        int landZ = czCell * com.psionics.world.DungeonChunkGenerator.CELL
                + com.psionics.world.DungeonChunkGenerator.LOWER_REGION_Z + 2;
        int fY = com.psionics.world.DungeonChunkGenerator.FLOOR_Y_L1;
        // 保证落点安全：脚下有地板，身体两格为空气
        if (level.getBlockState(new BlockPos(landX, fY, landZ)).isAir()) {
            level.setBlock(new BlockPos(landX, fY, landZ),
                    net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 2);
        }
        level.removeBlock(new BlockPos(landX, fY + 1, landZ), false);
        level.removeBlock(new BlockPos(landX, fY + 2, landZ), false);

        level.playSound(null, pos, SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.teleportTo(landX + 0.5, fY + 1.0, landZ + 0.5);
        serverLevel.playSound(null, new BlockPos(landX, fY + 1, landZ),
                SoundEvents.PORTAL_TRAVEL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.sendSystemMessage(Component.translatable("message.goldworks.dungeon_altar_tp"));
        return InteractionResult.CONSUME;
    }
}

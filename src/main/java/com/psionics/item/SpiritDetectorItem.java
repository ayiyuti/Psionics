package com.psionics.item;

import com.psionics.block.SpiritVeinBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * 灵脉探测器：右键探测当前整个区块的灵脉含量。
 * 按区块内灵脉档位构成给出总体评价：有充盈→充盈，有普通→普通，只有贫瘠→贫瘠，没有→无。
 * 冷却 2 秒。
 */
public class SpiritDetectorItem extends Item {

    public SpiritDetectorItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            LevelChunk chunk = level.getChunkAt(player.blockPosition());
            int barren = 0, normal = 0, rich = 0;
            // 遍历本区块 16x16×全高，统计各档位灵脉数量
            // LevelChunk 没有直接的方块遍历 API，改用坐标遍历（16x16×全高）
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();
            int minY = level.getMinBuildHeight();
            int maxY = level.getMaxBuildHeight();
            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    for (int y = minY; y < maxY; y++) {
                        var state = level.getBlockState(new BlockPos(x, y, z));
                        if (state.getBlock() instanceof SpiritVeinBlock) {
                            switch (state.getValue(SpiritVeinBlock.ABUNDANCE)) {
                                case 0 -> barren++;
                                case 2 -> rich++;
                                default -> normal++;
                            }
                        }
                    }
                }
            }
            if (barren + normal + rich == 0) {
                player.displayClientMessage(Component.translatable("msg.goldworks.detector_none")
                        .withStyle(ChatFormatting.GRAY), false);
            } else {
                String verdict = rich > 0 ? "msg.goldworks.detector_rich"
                        : normal > 0 ? "msg.goldworks.detector_normal"
                        : "msg.goldworks.detector_barren";
                player.displayClientMessage(Component.translatable("msg.goldworks.detector_result",
                        Component.translatable(verdict)).withStyle(ChatFormatting.GOLD), false);
            }
            player.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}

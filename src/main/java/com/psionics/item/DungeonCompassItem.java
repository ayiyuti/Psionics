package com.psionics.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/**
 * 地城罗盘：右键使用，在聊天栏显示最近的地下城竖井坐标与距离。
 * 不做指针渲染，纯查询工具；搜索半径 64 个区块。
 */
public class DungeonCompassItem extends Item {

    private static final int SEARCH_RADIUS = 64;

    public DungeonCompassItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            var tag = net.minecraft.tags.TagKey.create(Registries.STRUCTURE,
                    new ResourceLocation("goldworks", "dungeon_shafts"));
            var result = serverLevel.findNearestMapStructure(
                    tag, player.blockPosition(), SEARCH_RADIUS, false);
            if (result != null) {
                BlockPos pos = result;
                int dist = (int) Math.sqrt(player.distanceToSqr(
                        pos.getX() + 0.5, player.blockPosition().getY(), pos.getZ() + 0.5));
                player.sendSystemMessage(Component.translatable(
                        "message.goldworks.dungeon_compass", pos.getX(), pos.getZ(), dist));
            } else {
                player.sendSystemMessage(Component.translatable("message.goldworks.dungeon_compass_none"));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

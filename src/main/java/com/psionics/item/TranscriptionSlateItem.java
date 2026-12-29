package com.psionics.item;

import com.psionics.blockentity.SpellEditingTableBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 抄录石板：蹲下右键术法编辑台，把画布上的术式图抄进石板；
 * 石板 + 空术式弹在工作台合成出已编译的术式弹（石板不消耗，可反复用）。
 */
public class TranscriptionSlateItem extends Item {

    public TranscriptionSlateItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null) return InteractionResult.PASS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpellEditingTableBlockEntity table)) return InteractionResult.PASS;

        // 不蹲下：让方块的正常交互（打开界面）生效
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;

        if (!level.isClientSide) {
            SpellGraphCopy copy = readGrid(table);
            if (copy == null) {
                player.displayClientMessage(Component.literal("编辑台画布是空的，先在上面拼一个术式"), true);
                return InteractionResult.SUCCESS;
            }
            stack.getOrCreateTag().put("SpellGraph", copy.tag);
            player.displayClientMessage(Component.literal(
                    "已抄录术式：" + copy.describe).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.SUCCESS;
    }

    /** 画布快照：NBT + 一行描述（服务端抄录与提示共用） */
    private record SpellGraphCopy(CompoundTag tag, String describe) {}

    private static SpellGraphCopy readGrid(SpellEditingTableBlockEntity table) {
        var grid = table.getGrid();
        if (grid.pieces.isEmpty()) return null;
        // 校验：没拼完的术式不许抄
        String err = grid.validate();
        if (err != null) return null;
        return new SpellGraphCopy(grid.save(), grid.describe());
    }

    /** 合成时石板不消耗（像桶一样退回来） */
    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copy();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        var tag = stack.getTag();
        if (tag != null && tag.contains("SpellGraph")) {
            var graph = com.psionics.spell.SpellGraph.load(tag.getCompound("SpellGraph"));
            tip.add(Component.literal("已抄录：" + graph.describe()).withStyle(ChatFormatting.AQUA));
        } else {
            tip.add(Component.literal("蹲下右键术法编辑台抄录术式").withStyle(ChatFormatting.GRAY));
        }
        tip.add(Component.translatable("item.goldworks.transcription_slate.desc").withStyle(ChatFormatting.DARK_GRAY));
    }
}

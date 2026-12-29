package com.psionics.item;

import com.psionics.block.SpiritSpringBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 涌泉物品：挖下来时带上源矿信息（存在 BlockEntityTag 里），
 * 物品名和提示里显示是哪种矿的泉，放回去源信息自动恢复。
 */
public class SpiritSpringBlockItem extends BlockItem {

    public SpiritSpringBlockItem(Block block, Properties props) {
        super(block, props);
    }

    /** 从物品 NBT 里读源矿注册名，空串 = 未记录 */
    public static String getSourceId(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag == null ? "" : tag.getString("SourceId");
    }

    public static boolean isVein(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag != null && tag.getBoolean("IsVein");
    }

    public static int getAbundance(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag == null ? 0 : tag.getInt("Abundance");
    }

    /** 把源矿注册名转成本地化方块名；查不到就原样显示 */
    public static String describeSource(String sourceId) {
        try {
            ResourceLocation key = new ResourceLocation(sourceId);
            Block block = ForgeRegistries.BLOCKS.getValue(key);
            if (block != null) {
                return block.getName().getString();
            }
        } catch (Exception ignored) {
        }
        return sourceId;
    }

    @Override
    public Component getName(ItemStack stack) {
        String source = getSourceId(stack);
        if (source.isEmpty()) return super.getName(stack);
        return Component.literal("涌泉·" + describeSource(source));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String source = getSourceId(stack);
        if (source.isEmpty()) {
            tooltip.add(Component.literal("未记录源矿（放回后由原胚演化决定）")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            if (isVein(stack)) {
                int ab = getAbundance(stack);
                String grade = ab == 2 ? "充盈" : ab == 1 ? "普通" : "贫瘠";
                tooltip.add(Component.literal("源矿：灵脉（" + grade + "）")
                        .withStyle(ChatFormatting.AQUA));
            } else {
                tooltip.add(Component.literal("源矿：" + describeSource(source))
                        .withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(Component.literal("放回地面后源矿信息保留")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}

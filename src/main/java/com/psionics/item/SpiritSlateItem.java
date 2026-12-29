package com.psionics.item;

import com.psionics.blockentity.SpiritPedestalBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 灵能石板：魔法侧的"电池板"，放在灵能台座上充能。
 * 充能速度由环境灵能决定；充好的石板在充能模式下被消耗，抬升环境灵气。
 */
public class SpiritSlateItem extends Item {

    public SpiritSlateItem(Properties props) {
        super(props);
    }

    public static int getCharge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("Charge");
    }

    public static void setCharge(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt("Charge",
                Math.max(0, Math.min(SpiritPedestalBlockEntity.SLATE_CAPACITY, value)));
    }

    /** 血灵标记：在血灵之森充过能的石板，充进去的是血灵能，石板永久变成血灵石板 */
    public static boolean isBlood(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("BloodSoul");
    }

    public static void markBlood(ItemStack stack) {
        stack.getOrCreateTag().putBoolean("BloodSoul", true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return isBlood(stack)
                ? Component.translatable("item.goldworks.spirit_slate_blood")
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        if (isBlood(stack)) {
            tip.add(Component.literal("血灵能: " + getCharge(stack) + " / " + SpiritPedestalBlockEntity.SLATE_CAPACITY)
                    .withStyle(ChatFormatting.DARK_RED));
            tip.add(Component.translatable("item.goldworks.spirit_slate_blood.desc1").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tip.add(Component.literal("灵能: " + getCharge(stack) + " / " + SpiritPedestalBlockEntity.SLATE_CAPACITY)
                    .withStyle(ChatFormatting.AQUA));
            tip.add(Component.translatable("item.goldworks.spirit_slate.desc1").withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("item.goldworks.spirit_slate.desc2").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    // 能量条：像耐久条一样显示充能进度
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(getCharge(stack) * 13.0F / SpiritPedestalBlockEntity.SLATE_CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return isBlood(stack) ? 0xFF3030 : 0x40E0FF;
    }
}

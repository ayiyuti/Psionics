package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 灵能染色器：借鉴 PSI 的 Colorizer 机制。
 * 手持染色器右键灵能枪即可换色（不消耗，与装载术式核心一致），
 * 枪的能量条与弹体尾迹颜色会跟着变。
 */
public class SpiritColorizerItem extends Item {

    private final String colorId;
    private final int rgb;
    private final String displayName;

    public SpiritColorizerItem(String colorId, int rgb, String displayName, Properties props) {
        super(props);
        this.colorId = colorId;
        this.rgb = rgb;
        this.displayName = displayName;
    }

    public String getColorId() {
        return colorId;
    }

    public int getRgb() {
        return rgb;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("手持它右键术士发射器即可换色")
                .withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("或放进武器配置台的染色口（会消耗）")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}

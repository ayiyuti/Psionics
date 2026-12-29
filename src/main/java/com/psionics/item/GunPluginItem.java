package com.psionics.item;

import com.psionics.GoldWorks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 枪械插件：弹匣插件（mag）与核心插件（core），各分初级/中级/高级三档。
 *
 * 在武器配置台的插件槽换装：装上后枪的弹匣容量/灵能上限按档位生效，
 * 换装时旧插件退回槽位（可降级、可互换），插件不消耗。
 */
public class GunPluginItem extends Item {

    private final String pluginType; // "mag" / "core"
    private final String tier;       // "basic" / "medium" / "advanced"

    public GunPluginItem(String pluginType, String tier, Properties props) {
        super(props);
        this.pluginType = pluginType;
        this.tier = tier;
    }

    public String getPluginType() {
        return pluginType;
    }

    public String getTier() {
        return tier;
    }

    /** 按类型+档位取对应插件物品堆（换装退回旧插件用） */
    public static ItemStack stackOf(String type, String tier) {
        return switch (type + "_" + tier) {
            case "mag_basic" -> new ItemStack(GoldWorks.MAG_PLUGIN_BASIC.get());
            case "mag_medium" -> new ItemStack(GoldWorks.MAG_PLUGIN_MEDIUM.get());
            case "mag_advanced" -> new ItemStack(GoldWorks.MAG_PLUGIN_ADVANCED.get());
            case "core_basic" -> new ItemStack(GoldWorks.CORE_PLUGIN_BASIC.get());
            case "core_medium" -> new ItemStack(GoldWorks.CORE_PLUGIN_MEDIUM.get());
            default -> new ItemStack(GoldWorks.CORE_PLUGIN_ADVANCED.get());
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        if ("mag".equals(pluginType)) {
            int size = switch (tier) {
                case SpiritGunItem.TIER_BASIC -> 8;
                case SpiritGunItem.TIER_MEDIUM -> 12;
                case SpiritGunItem.TIER_ADVANCED -> 18;
                default -> SpiritGunItem.BASE_MAG_SIZE;
            };
            tip.add(Component.literal("弹匣容量 → " + size).withStyle(ChatFormatting.LIGHT_PURPLE));
            tip.add(Component.translatable("item.goldworks.gun_plugin.mag_desc").withStyle(ChatFormatting.GRAY));
        } else {
            int cap = switch (tier) {
                case SpiritGunItem.TIER_BASIC -> 1500;
                case SpiritGunItem.TIER_MEDIUM -> 2000;
                case SpiritGunItem.TIER_ADVANCED -> 3000;
                default -> SpiritGunItem.BASE_CAPACITY;
            };
            tip.add(Component.literal("灵能上限 → " + cap).withStyle(ChatFormatting.AQUA));
            tip.add(Component.translatable("item.goldworks.gun_plugin.core_desc").withStyle(ChatFormatting.GRAY));
        }
    }
}

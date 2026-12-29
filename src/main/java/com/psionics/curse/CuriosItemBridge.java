package com.psionics.curse;

import com.psionics.item.FortuneTalismanItem;
import com.psionics.item.PovertyRingItem;
import com.psionics.item.SpiritPendantItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Curios 接入桥：只有装了 Curios 才会被类加载，避免 NoClassDefFoundError。
 * 让两件饰品实现 ICurioItem，从而可以装备进饰品栏。
 * 设定：戴上就锁死（canUnequip=false），只有创造模式能摘下（Curios 在创造模式绕过该判断）。
 */
public final class CuriosItemBridge {
    private CuriosItemBridge() {}

    public static Item ring(Item.Properties props) {
        return new CuriosRing(props);
    }

    public static Item talisman(Item.Properties props) {
        return new CuriosTalisman(props);
    }

    public static Item pendant(Item.Properties props) {
        return new CuriosPendant(props);
    }

    private static class CuriosRing extends PovertyRingItem implements ICurioItem {
        public CuriosRing(Properties props) {
            super(props);
        }

        @Override
        public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
            return false; // 穷神之戒：戴上就摘不下来
        }
    }

    private static class CuriosTalisman extends FortuneTalismanItem implements ICurioItem {
        public CuriosTalisman(Properties props) {
            super(props);
        }
        // 财神符不锁定，可正常摘下（用户确认：只有穷神之戒锁定）
    }

    /** 灵能吊坠：穿戴时每 3 秒回 1 点生命（魔法侧提升个人实力） */
    private static class CuriosPendant extends SpiritPendantItem implements ICurioItem {
        public CuriosPendant(Properties props) {
            super(props);
        }

        @Override
        public void curioTick(SlotContext slotContext, ItemStack stack) {
            if (slotContext.entity() instanceof Player player
                    && !player.level().isClientSide
                    && player.tickCount % 60 == 0
                    && player.getHealth() < player.getMaxHealth()) {
                player.heal(1.0F);
            }
        }
    }
}

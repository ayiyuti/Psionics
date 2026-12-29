package com.psionics.client;

import com.psionics.ClientSetup;
import com.psionics.GoldWorks;
import com.psionics.item.SpiritGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 术式轮盘按键处理：手持术士发射器时按住呼出键（默认 R）打开圆形轮盘，
 * 轮盘界面自己监听松手事件完成选定。
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SpellWheelHandler {
    /** 上一 tick 呼出键是否按着（用于检测按下沿） */
    private static boolean wasDown = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            wasDown = false;
            return;
        }
        boolean down = ClientSetup.SPELL_WHEEL_KEY.isDown();
        // 按下沿：手持枪呼出术式轮盘、手持权杖呼出权杖轮盘（同一个 R 键）；松手由轮盘界面自己处理
        if (down && !wasDown && mc.screen == null) {
            for (InteractionHand hand : InteractionHand.values()) {
                var stack = mc.player.getItemInHand(hand);
                if (stack.getItem() instanceof SpiritGunItem) {
                    mc.setScreen(new SpellWheelScreen());
                    break;
                }
                if (stack.getItem() instanceof com.psionics.item.SpiritWandItem) {
                    mc.setScreen(new WandWheelScreen());
                    break;
                }
            }
        }
        wasDown = down;
    }
}

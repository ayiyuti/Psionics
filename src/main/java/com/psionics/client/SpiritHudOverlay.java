package com.psionics.client;

import com.psionics.item.SpiritLensItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 药剂式灵能长条：右上角一根竖直长条，像原版药水效果图标那样常驻。
 * 填充从下往上、带亮度渐变，顶端有一道随时间呼吸的光边；
 * 颜色随档位变化，条上方显示档位名（贫瘠/稀薄/平和/浓郁/充盈），
 * 下方小字显示数值。数值变化时平滑滑动，不生硬跳变。
 * 数值由服务端每秒经网络包同步（见 GoldWorksNetwork），超过 2.5 秒
 * 没收到更新就隐藏，避免显示过期数据。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SpiritHudOverlay {

    private static final long STALE_MS = 2500;

    private static final int[] TIER_COLORS = {
            0xFFA0A0A0, // 贫瘠：灰
            0xFF55FF55, // 稀薄：绿
            0xFF55FFFF, // 平和：青
            0xFFFFAA00, // 浓郁：金
            0xFFFF55FF  // 充盈：紫
    };

    private static final String[] TIER_NAMES = {"贫瘠", "稀薄", "平和", "浓郁", "充盈"};

    private static int energy = 0;
    private static float display = 0F;
    private static long lastUpdate = 0L;

    /** 网络包回调：刷新客户端缓存的能量值。 */
    public static void updateEnergy(int value) {
        energy = Math.max(0, Math.min(100, value));
        lastUpdate = System.currentTimeMillis();
    }

    private static boolean holdingLens(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getMainHandItem().getItem() instanceof SpiritLensItem
                || mc.player.getOffhandItem().getItem() instanceof SpiritLensItem;
    }

    /** 把颜色向白色提亮 f（0~1）。 */
    private static int lighten(int color, float f) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r += (int) ((255 - r) * f);
        g += (int) ((255 - g) * f);
        b += (int) ((255 - b) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay().id() != VanillaGuiOverlay.CROSSHAIR.id()) return;

        Minecraft mc = Minecraft.getInstance();
        if (!holdingLens(mc)) return;
        if (System.currentTimeMillis() - lastUpdate > STALE_MS) return;

        // 数值平滑滑动，不生硬跳变
        display += (energy - display) * 0.2F;
        if (Math.abs(energy - display) < 0.5F) display = energy;
        int shown = Math.round(display);

        GuiGraphics gui = event.getGuiGraphics();
        int barW = 11;
        int barH = 100;
        int x = gui.guiWidth() - barW - 6;
        int y = 10;

        // 外框：亮边 + 深底，双层描边
        gui.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xFF3A3A4E);
        gui.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xFF0B0B12);
        gui.fill(x, y, x + barW, y + barH, 0xFF22222E);

        // 每 20 点一道刻度线
        for (int mark = 20; mark < 100; mark += 20) {
            int ly = y + barH - barH * mark / 100;
            gui.fill(x, ly, x + barW, ly + 1, 0xFF15151E);
        }

        int tier = Math.min(4, shown / 20);
        int base = TIER_COLORS[tier];
        int bright = lighten(base, 0.45F);

        // 填充：从下往上，顶端亮、底部深，颜色随档位
        int fillH = barH * shown / 100;
        if (fillH > 0) {
            int top = y + barH - fillH;
            gui.fillGradient(x, top, x + barW, y + barH, bright, base);
            // 顶端呼吸光边
            float pulse = 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() * 0.005);
            gui.fill(x, top, x + barW, top + 2, lighten(base, 0.5F + 0.4F * pulse));
        }

        // 档位名：条上方居中，用档位色
        String name = TIER_NAMES[tier];
        gui.drawString(mc.font, name, x + (barW - mc.font.width(name)) / 2, y - 12, base, true);

        // 数值小字：条下方居中
        String num = shown + "/100";
        gui.drawString(mc.font, num, x + (barW - mc.font.width(num)) / 2, y + barH + 5, 0xFFFFFF, true);
    }
}

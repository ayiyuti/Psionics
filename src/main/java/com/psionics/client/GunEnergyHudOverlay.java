package com.psionics.client;

import com.psionics.item.SpiritGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 手持术士发射器时，屏幕右侧显示灵能能量条（竖直长条）。
 * 颜色跟随枪的染色，填充从下往上，下方小字显示数值。
 * 若同时手持灵能镜（镜条在最右），枪的能量条往左错开，两根不重叠。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class GunEnergyHudOverlay {

    private static float display = 0F;
    private static boolean initialized = false;

    private static ItemStackHolder heldGun(Minecraft mc) {
        if (mc.player == null) return null;
        for (InteractionHand hand : InteractionHand.values()) {
            var stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof SpiritGunItem) return new ItemStackHolder(stack);
        }
        return null;
    }

    /** 简单包装，方便在循环里返回非空引用。 */
    private record ItemStackHolder(net.minecraft.world.item.ItemStack stack) {}

    private static boolean holdingLens(Minecraft mc) {
        if (mc.player == null) return false;
        return mc.player.getMainHandItem().getItem() instanceof com.psionics.item.SpiritLensItem
                || mc.player.getOffhandItem().getItem() instanceof com.psionics.item.SpiritLensItem;
    }

    private static boolean holding(Minecraft mc, Class<?> itemClass) {
        if (mc.player == null) return false;
        return itemClass.isInstance(mc.player.getMainHandItem())
                || itemClass.isInstance(mc.player.getOffhandItem());
    }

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
        var holder = heldGun(mc);
        if (holder == null) {
            initialized = false;
            return;
        }
        var gun = holder.stack();

        int energy = SpiritGunItem.getEnergy(gun);
        int max = Math.max(1, SpiritGunItem.maxEnergy(gun));

        // 数值平滑滑动，切换枪或首次显示时不从旧值慢慢爬
        if (!initialized) {
            display = energy;
            initialized = true;
        }
        display += (energy - display) * 0.2F;
        if (Math.abs(energy - display) < 0.5F) display = energy;
        int shown = Math.round(display);

        GuiGraphics gui = event.getGuiGraphics();
        int barW = 11;
        int barH = 100;
        // 灵能镜条占最右侧、权杖条也在右侧时往左错开（连下方数字一起让开，不重叠）
        int x = gui.guiWidth() - barW - 6 - (holdingLens(mc) ? 45 : 0)
                - (holding(mc, com.psionics.item.SpiritWandItem.class) ? 45 : 0);
        int y = 10;

        int base = SpiritGunItem.getColorRgb(gun) | 0xFF000000;
        int bright = lighten(base, 0.45F);

        // 外框：亮边 + 深底，双层描边
        gui.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xFF3A3A4E);
        gui.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xFF0B0B12);
        gui.fill(x, y, x + barW, y + barH, 0xFF22222E);

        // 每 25% 一道刻度线
        for (int mark = 25; mark < 100; mark += 25) {
            int ly = y + barH - barH * mark / 100;
            gui.fill(x, ly, x + barW, ly + 1, 0xFF15151E);
        }

        // 填充：从下往上，顶端亮、底部深
        int fillH = barH * shown / max;
        if (fillH > 0) {
            int top = y + barH - fillH;
            gui.fillGradient(x, top, x + barW, y + barH, bright, base);
            // 顶端呼吸光边
            float pulse = 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() * 0.005);
            gui.fill(x, top, x + barW, top + 2, lighten(base, 0.5F + 0.4F * pulse));
        }

        // 数值小字：条下方居中
        String num = shown + "/" + max;
        gui.drawString(mc.font, num, x + (barW - mc.font.width(num)) / 2, y + barH + 5, 0xFFFFFF, true);
    }
}

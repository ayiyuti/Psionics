package com.psionics.client;

import com.psionics.item.SpiritGunItem;
import com.psionics.item.SpiritWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 手持灵能权杖时，屏幕右侧显示权杖灵能条（竖直长条，紫青色）。
 * 与枪的能量条同款样式：填充从下往上，下方小字显示数值。
 * 与灵能镜、术士发射器同持时自动往左错开，不重叠。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class WandEnergyHudOverlay {

    private static float display = 0F;
    private static boolean initialized = false;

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
        if (mc.player == null) return;
        ItemStack wand = null;
        for (InteractionHand hand : InteractionHand.values()) {
            var stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof SpiritWandItem) {
                wand = stack;
                break;
            }
        }
        if (wand == null) {
            initialized = false;
            return;
        }

        int energy = SpiritGunItem.getEnergy(wand);
        int max = Math.max(1, SpiritWandItem.CAPACITY);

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
        // 灵能镜条占最右侧、枪条也在右侧时往左错开
        int x = gui.guiWidth() - barW - 6
                - (holding(mc, com.psionics.item.SpiritLensItem.class) ? 45 : 0)
                - (holding(mc, SpiritGunItem.class) ? 45 : 0);
        int y = 10;

        int base = 0xB08CFF; // 权杖紫青色
        int bright = lighten(base, 0.45F);

        gui.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xFF3A3A4E);
        gui.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xFF0B0B12);
        gui.fill(x, y, x + barW, y + barH, 0xFF22222E);

        for (int mark = 25; mark < 100; mark += 25) {
            int ly = y + barH - barH * mark / 100;
            gui.fill(x, ly, x + barW, ly + 1, 0xFF15151E);
        }

        int fillH = barH * shown / max;
        if (fillH > 0) {
            int top = y + barH - fillH;
            gui.fillGradient(x, top, x + barW, y + barH, bright, base);
            float pulse = 0.5F + 0.5F * (float) Math.sin(System.currentTimeMillis() * 0.005);
            gui.fill(x, top, x + barW, top + 2, lighten(base, 0.5F + 0.4F * pulse));
        }

        String num = shown + "/" + max;
        gui.drawString(mc.font, num, x + (barW - mc.font.width(num)) / 2, y + barH + 5, 0xFFFFFF, true);
    }
}

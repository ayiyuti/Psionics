package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.SpiritSolidifierMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SpiritSolidifierScreen extends AbstractContainerScreen<SpiritSolidifierMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_solidifier_gui.png");
    private static final ResourceLocation ENERGY_BAR = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_bar.png");
    private static final ResourceLocation ENERGY_FILL = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_fill.png");
    private static final ResourceLocation ARROW = new ResourceLocation(GoldWorks.MODID, "textures/gui/progress_arrow.png");
    private static final ResourceLocation MOLTEN = new ResourceLocation(GoldWorks.MODID, "textures/gui/molten_coin.png");
    /** 储槽内槽的液面总高（像素）：内槽 (31,18)-(43,70)，高 53 */
    private static final int TANK_X = 31, TANK_Y = 18, TANK_W = 13, TANK_H = 53;

    public SpiritSolidifierScreen(SpiritSolidifierMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 准心指到液态储槽上：显示液量
        if (this.isHovering(30, 17, 15, 55, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("熔融灵能液: %d / %d mB", this.menu.getFluidAmount(), SpiritSolidifierMenu.TANK_CAPACITY)),
                    mouseX, mouseY);
        }

        // 准心指到电量条上：显示当前电量
        if (this.isHovering(57, 53, 14, 14, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("电量: %d / %d FE", this.menu.getEnergyStored(), SpiritSolidifierMenu.ENERGY_CAPACITY)),
                    mouseX, mouseY);
        }

        // 准心指到箭头上：显示固化进度
        if (this.isHovering(79, 35, 24, 16, mouseX, mouseY)) {
            int progress = this.menu.getProgress();
            int total = Math.max(1, this.menu.getTotalTime());
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("固化进度: %d / %d（%d%%）", progress, total, progress * 100 / total)),
                    mouseX, mouseY);
        }

        // 准心指到进液口上：提示倒液
        if (this.isHovering(79, 17, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("进液口：放熔融灵能液桶倒液进储槽（一桶 1000 mB）"),
                    mouseX, mouseY);
        }

        // 准心指到出液口上：提示装液
        if (this.isHovering(102, 17, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("出液口：放空桶从储槽装液（一桶 1000 mB）"),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // 显式声明纹理尺寸 176x166，避免被按 256x256 采样导致界面错位
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 176, 166);

        // 液面：从下往上涨，高度 = 液量 / 容量
        int amount = this.menu.getFluidAmount();
        if (amount > 0) {
            int h = Math.min(TANK_H, amount * TANK_H / SpiritSolidifierMenu.TANK_CAPACITY);
            guiGraphics.blit(MOLTEN, this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_H - h,
                    0, TANK_H - h, TANK_W, h);
        }

        // 电量条：先画空槽背景，再按存量从下往上亮（填充 12x12，画在 (58,54)）
        guiGraphics.blit(ENERGY_BAR, this.leftPos + 57, this.topPos + 53, 0, 0, 14, 14);
        int stored = this.menu.getEnergyStored();
        int fh = Math.min(12, stored * 12 / SpiritSolidifierMenu.ENERGY_CAPACITY);
        if (fh > 0) {
            guiGraphics.blit(ENERGY_FILL, this.leftPos + 58, this.topPos + 54 + 12 - fh, 0, 12 - fh, 12, fh);
        }

        // 箭头：按固化进度从左往右亮（24x16，画在 (79,35)）
        int progress = this.menu.getProgress();
        int total = Math.max(1, this.menu.getTotalTime());
        if (progress > 0) {
            int w = Math.min(24, progress * 24 / total);
            guiGraphics.blit(ARROW, this.leftPos + 79, this.topPos + 35, 0, 0, w, 16);
        }
    }
}

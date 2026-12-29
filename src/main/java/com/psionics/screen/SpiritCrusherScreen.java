package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.SpiritCrusherMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SpiritCrusherScreen extends AbstractContainerScreen<SpiritCrusherMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_crusher_gui.png");
    private static final ResourceLocation ENERGY_BAR = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_bar.png");
    private static final ResourceLocation ENERGY_FILL = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_fill.png");
    private static final ResourceLocation ARROW = new ResourceLocation(GoldWorks.MODID, "textures/gui/progress_arrow.png");

    public SpiritCrusherScreen(SpiritCrusherMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 准心指到电量条上：显示当前电量
        if (this.isHovering(57, 53, 14, 14, mouseX, mouseY)) {
            int stored = this.menu.getEnergyStored();
            int cap = this.menu.getEnergyCapacity();
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("电量: %d / %d FE", stored, cap)),
                    mouseX, mouseY);
        }

        // 准心指到箭头上：显示粉碎进度
        if (this.isHovering(79, 35, 24, 16, mouseX, mouseY)) {
            int progress = this.menu.getProgress();
            int total = Math.max(1, this.menu.getTotalTime());
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("粉碎进度: %d / %d（%d%%）", progress, total, progress * 100 / total)),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // 显式声明纹理尺寸 176x166，避免被按 256x256 采样导致界面错位
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 176, 166);

        // 电量条：先画空槽背景，再按存量从下往上亮（填充 12x12，画在 (58,54)）
        guiGraphics.blit(ENERGY_BAR, this.leftPos + 57, this.topPos + 53, 0, 0, 14, 14);
        int stored = this.menu.getEnergyStored();
        int cap = Math.max(1, this.menu.getEnergyCapacity());
        int fh = Math.min(12, stored * 12 / cap);
        if (fh > 0) {
            guiGraphics.blit(ENERGY_FILL, this.leftPos + 58, this.topPos + 54 + 12 - fh, 0, 12 - fh, 12, fh);
        }

        // 箭头：按粉碎进度从左往右亮（24x16，画在 (79,35)）
        int progress = this.menu.getProgress();
        int total = Math.max(1, this.menu.getTotalTime());
        if (progress > 0) {
            int w = Math.min(24, progress * 24 / total);
            guiGraphics.blit(ARROW, this.leftPos + 79, this.topPos + 35, 0, 0, w, 16);
        }
    }
}

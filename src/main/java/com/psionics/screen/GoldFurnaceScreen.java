package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.GoldFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class GoldFurnaceScreen extends AbstractContainerScreen<GoldFurnaceMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/gold_furnace_gui.png");
    private static final ResourceLocation FLAME = new ResourceLocation(GoldWorks.MODID, "textures/gui/flame_lit.png");
    private static final ResourceLocation ARROW = new ResourceLocation(GoldWorks.MODID, "textures/gui/progress_arrow.png");

    public GoldFurnaceScreen(GoldFurnaceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 准心指到火苗上：显示剩余燃烧时间
        if (this.isHovering(57, 53, 14, 14, mouseX, mouseY)) {
            int burn = this.menu.getBurnTime();
            int burnTotal = Math.max(1, this.menu.getBurnTimeTotal());
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("燃烧时间: %d / %d tick（约 %d 秒）", burn, burnTotal, burn / 20)),
                    mouseX, mouseY);
        }

        // 准心指到箭头上：显示烧炼进度
        if (this.isHovering(79, 35, 24, 16, mouseX, mouseY)) {
            int cook = this.menu.getCookTime();
            int cookTotal = Math.max(1, this.menu.getCookTimeTotal());
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("烧炼进度: %d / %d（%d%%）", cook, cookTotal, cook * 100 / cookTotal)),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // 火苗：按剩余燃烧时间从下往上亮（14x14，画在 (57,53)）
        // v 取 14-fh：填充越高，显示贴图越靠上的部分，火苗形状才正确
        int burn = this.menu.getBurnTime();
        int burnTotal = Math.max(1, this.menu.getBurnTimeTotal());
        if (burn > 0) {
            int fh = Math.min(14, burn * 14 / burnTotal);
            guiGraphics.blit(FLAME, this.leftPos + 57, this.topPos + 53 + 14 - fh, 0, 14 - fh, 14, fh);
        }

        // 箭头：按烧炼进度从左往右亮（24x16，画在 (79,35)）
        int cook = this.menu.getCookTime();
        int cookTotal = Math.max(1, this.menu.getCookTimeTotal());
        if (cook > 0) {
            int w = Math.min(24, cook * 24 / cookTotal);
            guiGraphics.blit(ARROW, this.leftPos + 79, this.topPos + 35, 0, 0, w, 16);
        }
    }
}

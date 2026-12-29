package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.GoldCoinMintMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GoldCoinMintScreen extends AbstractContainerScreen<GoldCoinMintMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/gold_mint_gui.png");
    private static final ResourceLocation ARROW = new ResourceLocation(GoldWorks.MODID, "textures/gui/progress_arrow.png");
    private static final ResourceLocation MOLTEN = new ResourceLocation(GoldWorks.MODID, "textures/gui/molten_coin.png");
    private static final ResourceLocation ENERGY_BAR = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_bar.png");
    private static final ResourceLocation ENERGY_FILL = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_energy_fill.png");
    /** 储槽内槽的液面总高（像素）：内槽 (31,18)-(43,70)，高 53 */
    private static final int TANK_X = 31, TANK_Y = 18, TANK_W = 13, TANK_H = 53;

    public GoldCoinMintScreen(GoldCoinMintMenu menu, Inventory inv, Component title) {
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
        if (this.isHovering(152, 40, 14, 14, mouseX, mouseY)) {
            int stored = this.menu.getEnergyStored();
            int cap = this.menu.getEnergyCapacity();
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("电量: %d / %d FE", stored, cap)),
                    mouseX, mouseY);
        }

        // 准心指到箭头上：显示铸造进度
        if (this.isHovering(79, 35, 24, 16, mouseX, mouseY)) {
            int prog = this.menu.getMintProgress();
            int total = Math.max(1, this.menu.getMintTimeTotal());
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("铸造进度: %d / %d（%d%%）", prog, total, prog * 100 / total)),
                    mouseX, mouseY);
        }

        // 准心指到进液口上：提示倒液
        if (this.isHovering(56, 35, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("进液口：放液态钱币桶倒液进储槽（一桶 1000 mB）"),
                    mouseX, mouseY);
        }

        // 准心指到出液口上：提示装液
        if (this.isHovering(120, 35, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("出液口：放空桶从储槽装液（一桶 1000 mB）"),
                    mouseX, mouseY);
        }

        // 准心指到模板格上：提示模板用途
        if (this.isHovering(79, 57, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("放硬币模板铸灵能金币，放锭模板铸灵能金锭（模板不消耗）"),
                    mouseX, mouseY);
        }

        // 准心指到液态钱币储槽上：显示液量
        if (this.isHovering(30, 17, 15, 55, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal(String.format("液态钱币: %d / %d mB（1000 mB 铸 1 件）", this.menu.getFluidAmount(), this.menu.getTankCapacity())),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // 电量条：先画空槽背景，再按存量从下往上亮（填充 12x12，画在 (153,41)）
        guiGraphics.blit(ENERGY_BAR, this.leftPos + 152, this.topPos + 40, 0, 0, 14, 14);
        int stored = this.menu.getEnergyStored();
        int cap = Math.max(1, this.menu.getEnergyCapacity());
        int fh = Math.min(12, stored * 12 / cap);
        if (fh > 0) {
            guiGraphics.blit(ENERGY_FILL, this.leftPos + 153, this.topPos + 41 + 12 - fh, 0, 12 - fh, 12, fh);
        }

        // 模板格底（原版槽位配色：浅边 + 深底）
        guiGraphics.fill(this.leftPos + 79, this.topPos + 57, this.leftPos + 97, this.topPos + 75, 0xFF8B8B8B);
        guiGraphics.fill(this.leftPos + 80, this.topPos + 58, this.leftPos + 96, this.topPos + 74, 0xFF373737);

        // 箭头：按铸造进度从左往右亮（24x16，画在 (79,35)）
        int prog = this.menu.getMintProgress();
        int total = Math.max(1, this.menu.getMintTimeTotal());
        if (prog > 0) {
            int w = Math.min(24, prog * 24 / total);
            guiGraphics.blit(ARROW, this.leftPos + 79, this.topPos + 35, 0, 0, w, 16);
        }

        // 液态钱币储槽：液面从下往上涨，高度 = 液量 / 容量
        int amount = this.menu.getFluidAmount();
        int capacity = Math.max(1, this.menu.getTankCapacity());
        if (amount > 0) {
            int h = Math.min(TANK_H, amount * TANK_H / capacity);
            guiGraphics.blit(MOLTEN, this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_H - h,
                    0, TANK_H - h, TANK_W, h);
        }
    }
}

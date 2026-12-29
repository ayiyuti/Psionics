package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.GoldFluidTankMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GoldFluidTankScreen extends AbstractContainerScreen<GoldFluidTankMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/fluid_tank_gui.png");
    private static final ResourceLocation MOLTEN = new ResourceLocation(GoldWorks.MODID, "textures/gui/molten_coin.png");
    /** 储槽内槽的液面总高（像素）：内槽 (31,18)-(43,70)，高 53 */
    private static final int TANK_X = 31, TANK_Y = 18, TANK_W = 13, TANK_H = 53;

    public GoldFluidTankScreen(GoldFluidTankMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 准心指到装液口：放空桶装液
        if (this.isHovering(79, 35, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("装液口：放空桶装液（一桶 1000 mB）"),
                    mouseX, mouseY);
        }
        // 准心指到倒液口：放含液体的桶倒液
        if (this.isHovering(97, 35, 18, 18, mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("倒液口：放含液体的桶倒液"),
                    mouseX, mouseY);
        }

        // 准心指到储槽上：显示液量（成组时附上罐数）
        if (this.isHovering(30, 17, 15, 55, mouseX, mouseY)) {
            String text = String.format("液量: %d / %d mB", this.menu.getFluidAmount(), this.menu.getTankCapacity());
            if (this.menu.getGroupSize() > 1) {
                text += String.format("（%d 罐连通）", this.menu.getGroupSize());
            }
            guiGraphics.renderTooltip(this.font, Component.literal(text), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // 储槽：液面从下往上涨，高度 = 液量 / 容量
        int amount = this.menu.getFluidAmount();
        int capacity = Math.max(1, this.menu.getTankCapacity());
        if (amount > 0) {
            int h = Math.min(TANK_H, amount * TANK_H / capacity);
            guiGraphics.blit(MOLTEN, this.leftPos + TANK_X, this.topPos + TANK_Y + TANK_H - h,
                    0, TANK_H - h, TANK_W, h);
        }
    }
}

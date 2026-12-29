package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.GoldCoinGeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;


public class GoldCoinGeneratorScreen extends AbstractContainerScreen<GoldCoinGeneratorMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/gold_machine_gui.png");
    private static final ResourceLocation ENERGY = new ResourceLocation(GoldWorks.MODID, "textures/gui/energy_fill.png");

    public GoldCoinGeneratorScreen(GoldCoinGeneratorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 准心指到能量条上时，显示当前电量
        if (this.isHovering(138, 19, 12, 54, mouseX, mouseY)) {
            int energy = this.menu.getEnergy();
            int max = this.menu.getMaxEnergy();
            int percent = max > 0 ? energy * 100 / max : 0;
            guiGraphics.renderTooltip(this.font,
                    java.util.List.<Component>of(
                            Component.literal("电量: " + energy + " / " + max + " FE"),
                            Component.literal("已充 " + percent + "%")
                    ),
                    java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // 能量条：按比例从下往上亮（填充图 12x54，画在 (138,19)）
        // v 取 54-h：填充越高，显示贴图越靠上的部分，颜色渐变才正确
        int energy = this.menu.getEnergy();
        int max = this.menu.getMaxEnergy();
        if (max > 0 && energy > 0) {
            int h = Math.min(54, energy * 54 / max);
            guiGraphics.blit(ENERGY, this.leftPos + 138, this.topPos + 19 + 54 - h, 0, 54 - h, 12, h);
        }
    }
}

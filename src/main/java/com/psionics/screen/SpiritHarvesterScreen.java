package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.menu.SpiritHarvesterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class SpiritHarvesterScreen extends AbstractContainerScreen<SpiritHarvesterMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/spirit_harvester_gui.png");
    private static final ResourceLocation ENERGY = new ResourceLocation(GoldWorks.MODID, "textures/gui/energy_fill.png");

    public SpiritHarvesterScreen(SpiritHarvesterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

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
        // 精准采集按钮提示
        if (isOverSilkButton(mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    java.util.List.<Component>of(
                            Component.literal("精准采集"),
                            Component.literal("开启后直接采下灵脉方块本身（可再放置）")
                    ),
                    java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    private boolean isOverSilkButton(double mouseX, double mouseY) {
        int bx = this.leftPos + 8, by = this.topPos + 36;
        return mouseX >= bx && mouseX < bx + 48 && mouseY >= by && mouseY < by + 16;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverSilkButton(mouseX, mouseY)) {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int energy = this.menu.getEnergy();
        int max = this.menu.getMaxEnergy();
        if (max > 0 && energy > 0) {
            int h = Math.min(54, energy * 54 / max);
            guiGraphics.blit(ENERGY, this.leftPos + 138, this.topPos + 19 + (54 - h), 0, 54 - h, 12, h, 12, 54);
        }

        // 精准采集开关按钮（左上区，产物缓冲标签下方）
        boolean silk = this.menu.isSilkTouch();
        int bx = this.leftPos + 8, by = this.topPos + 36;
        guiGraphics.fill(bx, by, bx + 48, by + 16, silk ? 0xFF2E5B2E : 0xFF3C3C3C);
        guiGraphics.renderOutline(bx, by, 48, 16, silk ? 0xFF7BD67B : 0xFF8B8B8B);
        guiGraphics.drawCenteredString(this.font, silk ? "精准:开" : "精准:关", bx + 24, by + 4, silk ? 0x9FFF9F : 0xC8C8C8);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        guiGraphics.drawString(this.font, Component.literal("产物缓冲"), 8, 24, 0x404040, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }
}

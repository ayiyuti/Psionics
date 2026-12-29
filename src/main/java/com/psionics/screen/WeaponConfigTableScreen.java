package com.psionics.screen;

import com.psionics.GoldWorks;
import com.psionics.blockentity.WeaponConfigTableBlockEntity;
import com.psionics.item.SpiritGunItem;
import com.psionics.menu.WeaponConfigTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 武器配置台界面。
 * 状态显示：染色口旁画当前颜色色块（悬停看颜色名），
 * 悬停枪槽看弹匣/灵能/升级详情；容量外的弹匣格画锁定遮罩。
 */
public class WeaponConfigTableScreen extends AbstractContainerScreen<WeaponConfigTableMenu> {
    private static final ResourceLocation BG = new ResourceLocation(GoldWorks.MODID, "textures/gui/weapon_config_gui.png");

    /** 色块位置（相对界面左上角） */
    private static final int SWATCH_X = 46, SWATCH_Y = 20, SWATCH_SIZE = 12;

    public WeaponConfigTableScreen(WeaponConfigTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    private ItemStack gun() {
        return this.menu.getSlot(0).getItem();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        // 悬停色块：显示当前染色
        if (this.isHovering(SWATCH_X, SWATCH_Y, SWATCH_SIZE, SWATCH_SIZE, mouseX, mouseY) && !gun().isEmpty()) {
            guiGraphics.renderTooltip(this.font,
                    Component.literal("当前染色: " + SpiritGunItem.getColorName(gun())),
                    mouseX, mouseY);
        }
        // 悬停枪槽：显示配置详情
        if (this.isHovering(80, 18, 16, 16, mouseX, mouseY) && !gun().isEmpty()) {
            ItemStack gun = gun();
            guiGraphics.renderTooltip(this.font,
                    Component.literal("弹匣: " + SpiritGunItem.countRounds(gun) + " / " + SpiritGunItem.magSize(gun)
                            + "\n灵能: " + SpiritGunItem.getEnergy(gun) + " / " + SpiritGunItem.maxEnergy(gun)
                            + "\n弹匣插件: " + SpiritGunItem.pluginTierName(SpiritGunItem.getMagPlugin(gun))
                            + "\n核心插件: " + SpiritGunItem.pluginTierName(SpiritGunItem.getCorePlugin(gun))),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 176, 166);

        // 当前染色色块（带深色描边）
        ItemStack gun = gun();
        int color = gun.isEmpty() ? 0x303030 : SpiritGunItem.getColorRgb(gun);
        int x = this.leftPos + SWATCH_X, y = this.topPos + SWATCH_Y;
        guiGraphics.fill(x - 1, y - 1, x + SWATCH_SIZE + 1, y + SWATCH_SIZE + 1, 0xFF373737);
        guiGraphics.fill(x, y, x + SWATCH_SIZE, y + SWATCH_SIZE, 0xFF000000 | color);

        // 锁定的弹匣格：画深色遮罩 + 小锁纹
        int usable = this.menu.getBe().usableMagSlots();
        for (int i = 0; i < 18; i++) {
            if (i >= usable) {
                int col = i % 9;
                int row = i / 9;
                int sx = this.leftPos + 8 + col * 18;
                int sy = this.topPos + 40 + row * 18;
                guiGraphics.fill(sx, sy, sx + 16, sy + 16, 0x6A0A0A0A);
                guiGraphics.fill(sx + 7, sy + 3, sx + 9, sy + 13, 0x90303030);
                guiGraphics.fill(sx + 4, sy + 6, sx + 12, sy + 8, 0x90303030);
            }
        }
    }
}

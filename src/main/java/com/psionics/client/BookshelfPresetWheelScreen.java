package com.psionics.client;

import com.psionics.blockentity.SpiritBookshelfBlockEntity;
import com.psionics.network.GoldWorksNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * 灵能书架预设轮盘：右键书架呼出，六档预设环绕排列，
 * 指哪点哪一步到位，只扣所选档位的切换费（点当前档不扣费）。
 * 当前档描紫边；中心显示当前预设与灵能余量。
 */
public class BookshelfPresetWheelScreen extends Screen {

    private static final int RADIUS = 70;

    private final BlockPos pos;
    private int currentPreset;
    private int energy;
    private int hovered = -1;
    private final int[] centerX = new int[1];
    private final int[] centerY = new int[1];

    public BookshelfPresetWheelScreen(BlockPos pos) {
        super(Component.literal("书架预设"));
        this.pos = pos;
    }

    private int optionCount() {
        return SpiritBookshelfBlockEntity.PRESETS.length;
    }

    @Override
    protected void init() {
        centerX[0] = this.width / 2;
        centerY[0] = this.height / 2;
        refreshState();
    }

    /** 从客户端方块实体读当前预设与灵能（方块实体会同步这两项） */
    private void refreshState() {
        var level = Minecraft.getInstance().level;
        currentPreset = 0;
        energy = 0;
        if (level != null && level.getBlockEntity(pos) instanceof SpiritBookshelfBlockEntity shelf) {
            currentPreset = shelf.getPreset();
            energy = shelf.getEnergy();
        }
    }

    /** 鼠标位置 → 环上的预设下标（-1 = 不在环上） */
    private int hoveredIndex(double mx, double my) {
        double dx = mx - centerX[0];
        double dy = my - centerY[0];
        if (Math.sqrt(dx * dx + dy * dy) < 26) return -1;
        double deg = Math.toDegrees(Math.atan2(dy, dx));
        double rel = ((deg + 90.0) % 360.0 + 360.0) % 360.0;
        double step = 360.0 / optionCount();
        return (int) Math.round(rel / step) % optionCount();
    }

    private void confirm(int index) {
        if (index >= 0) {
            GoldWorksNetwork.sendSetBookshelfPreset(pos, index);
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        gfx.fill(0, 0, this.width, this.height, 0x88000000);
        hovered = hoveredIndex(mouseX, mouseY);

        var presets = SpiritBookshelfBlockEntity.PRESETS;
        for (int i = 0; i < presets.length; i++) {
            double angle = Math.toRadians(-90.0 + 360.0 * i / presets.length);
            int ix = centerX[0] + (int) Math.round(Math.cos(angle) * RADIUS);
            int iy = centerY[0] + (int) Math.round(Math.sin(angle) * RADIUS);
            boolean isHover = i == hovered;
            boolean isCur = i == currentPreset;
            String label = presets[i].name();
            String cost = "切" + presets[i].switchCost() + " / 秒" + presets[i].upkeep();
            int half = this.font.width(label) / 2 + 8;
            if (isHover) {
                gfx.fill(ix - half, iy - 13, ix + half, iy + 11, 0xCCFFFFFF);
            } else if (isCur) {
                gfx.fill(ix - half, iy - 13, ix + half, iy + 11, 0x80B060FF);
            } else {
                gfx.fill(ix - half, iy - 13, ix + half, iy + 11, 0x66000000);
            }
            gfx.drawCenteredString(this.font, label, ix, iy - 9,
                    isHover ? 0xFF000000 : 0xFFFFFFFF);
            gfx.drawCenteredString(this.font, cost, ix, iy + 2,
                    isHover ? 0xFF555555 : 0xFFCCCCCC);
            gfx.drawCenteredString(this.font, String.valueOf(i + 1), ix, iy + 24,
                    isHover ? 0xFFFFFF00 : 0xFF999999);
        }

        // 中心信息：当前预设与灵能
        var cur = presets[currentPreset];
        gfx.drawCenteredString(this.font, "当前预设", centerX[0], centerY[0] - 26, 0xFFCCCCCC);
        gfx.drawCenteredString(this.font, cur.name(), centerX[0], centerY[0] - 12, 0xFFB060FF);
        gfx.drawCenteredString(this.font, "灵能 " + energy + "/" + SpiritBookshelfBlockEntity.CAPACITY,
                centerX[0], centerY[0] + 2, 0xFF88DDFF);
        gfx.drawCenteredString(this.font, hovered >= 0 ? "点击选定「" + presets[hovered].name() + "」"
                        : "点击环上预设一步切换 · 点当前档不扣灵能",
                centerX[0], centerY[0] + 20, 0xFFEEEEEE);
        gfx.drawCenteredString(this.font, "按 1-6 也可直接选定 · Esc 关闭",
                centerX[0], this.height - 30, 0xFF888888);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int idx = hoveredIndex(mouseX, mouseY);
        if (idx >= 0) {
            confirm(idx);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        // 数字键 1-6 直接选定对应预设
        if (key >= org.lwjgl.glfw.GLFW.GLFW_KEY_1 && key < org.lwjgl.glfw.GLFW.GLFW_KEY_1 + optionCount()) {
            confirm(key - org.lwjgl.glfw.GLFW.GLFW_KEY_1);
            return true;
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_E) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

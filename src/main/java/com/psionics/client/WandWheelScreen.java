package com.psionics.client;

import com.psionics.ClientSetup;
import com.psionics.item.SpiritWandItem;
import com.psionics.network.GoldWorksNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 权杖功能轮盘（长按式）：按住呼出键（默认 R）期间显示圆形轮盘，
 * 三个功能：发射术式弹 / 装置状态更换 / 设备连接。
 * 鼠标指向哪个功能就预览哪个，松开呼出键即选定；指着中心松开 = 取消。
 */
public class WandWheelScreen extends Screen {

    private static final int RADIUS = 62;
    private static final String[] OPTIONS = {
            "发射术式弹", "装置状态更换", "设备连接"
    };

    private int currentMode;
    private int selected;
    /** 当前鼠标指向的功能下标，-1 = 指着中心（松手取消） */
    private int hovered = -1;
    private int centerX;
    private int centerY;

    public WandWheelScreen() {
        super(Component.literal("权杖轮盘"));
    }

    @Override
    protected void init() {
        centerX = this.width / 2;
        centerY = this.height / 2;
        currentMode = findWandMode();
        selected = Math.max(0, Math.min(currentMode, OPTIONS.length - 1));
    }

    /** 找到手上权杖的当前模式，没找到返回 0 */
    private int findWandMode() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof SpiritWandItem) {
                return SpiritWandItem.getMode(stack);
            }
        }
        return 0;
    }

    /** 鼠标位置 → 环上的功能下标（-1 = 不在环上）。按角度分区判定，命中范围大 */
    private int hoveredIndex(double mx, double my) {
        double dx = mx - centerX;
        double dy = my - centerY;
        double dist = Math.sqrt(dx * dx + dy * dy);
        // 离中心太近算指着中心（取消），其余按角度就近分区
        if (dist < 24) return -1;
        double deg = Math.toDegrees(Math.atan2(dy, dx));
        // 第 i 个功能在 -90 + 360*i/n 度；把鼠标角度归一化后按就近分区取下标
        double rel = deg + 90.0;
        rel = ((rel % 360.0) + 360.0) % 360.0;
        double step = 360.0 / OPTIONS.length;
        return (int) Math.round(rel / step) % OPTIONS.length;
    }

    /** 松开呼出键：选定指向的功能并关闭；指着中心松开 = 取消 */
    private void confirm() {
        if (hovered >= 0) {
            selected = hovered;
            GoldWorksNetwork.sendSetWandMode(selected);
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // 半透明暗背景
        gfx.fill(0, 0, this.width, this.height, 0x88000000);

        hovered = hoveredIndex(mouseX, mouseY);

        // 环绕排列功能：悬停高亮，当前模式描紫边
        for (int i = 0; i < OPTIONS.length; i++) {
            double angle = Math.toRadians(-90.0 + 360.0 * i / OPTIONS.length);
            int ix = centerX + (int) Math.round(Math.cos(angle) * RADIUS);
            int iy = centerY + (int) Math.round(Math.sin(angle) * RADIUS);
            boolean isHover = i == hovered;
            boolean isCur = i == currentMode;
            String label = OPTIONS[i];
            int half = this.font.width(label) / 2 + 6;
            if (isHover) {
                gfx.fill(ix - half, iy - 11, ix + half, iy + 9, 0xCCFFFFFF);
            } else if (isCur) {
                gfx.fill(ix - half, iy - 11, ix + half, iy + 9, 0x80B060FF);
            } else {
                gfx.fill(ix - half, iy - 11, ix + half, iy + 9, 0x66000000);
            }
            gfx.drawCenteredString(this.font, label, ix, iy - 4,
                    isHover ? 0xFF000000 : 0xFFFFFFFF);
            gfx.drawCenteredString(this.font, String.valueOf(i + 1), ix, iy + 22,
                    isHover ? 0xFFFFFF00 : 0xFF999999);
        }

        // 中心信息
        String shown = OPTIONS[hovered >= 0 ? hovered : currentMode];
        gfx.drawCenteredString(this.font, hovered >= 0 ? "松开选定" : "当前模式",
                centerX, centerY - 22, 0xFFCCCCCC);
        gfx.drawCenteredString(this.font, shown, centerX, centerY - 8, 0xFFB060FF);
        gfx.drawCenteredString(this.font, "长按转动 · 指向功能后松开选定 · 指着中心松开取消",
                centerX, this.height - 30, 0xFF888888);
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        // 松开呼出键 = 确认选择（指着中心则取消）
        if (ClientSetup.SPELL_WHEEL_KEY.matches(key, scanCode)) {
            confirm();
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int idx = hoveredIndex(mouseX, mouseY);
        if (idx >= 0) {
            hovered = idx;
            confirm();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        selected = Math.floorMod(selected + (delta > 0 ? -1 : 1), OPTIONS.length);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

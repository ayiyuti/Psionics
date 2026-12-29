package com.psionics.client;

import com.psionics.ClientSetup;
import com.psionics.item.SpellRoundItem;
import com.psionics.item.SpiritGunItem;
import com.psionics.network.GoldWorksNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 术式轮盘（长按式）：按住呼出键（默认 R）期间显示圆形轮盘，
 * 鼠标指向哪个弹就预览哪个，松开呼出键即选定并关闭。
 * 指着中心空白处松开 = 取消，不换弹。点击直接选定、滚轮预览仍然保留。
 */
public class SpellWheelScreen extends Screen {

    private static final int RADIUS = 62;
    private static final int ICON_HALF = 10;

    private final List<ItemStack> rounds = new ArrayList<>();
    private int selected;
    /** 当前鼠标指向的弹下标，-1 = 指着中心（松手取消） */
    private int hovered = -1;
    private int centerX;
    private int centerY;

    public SpellWheelScreen() {
        super(Component.literal("术式轮盘"));
    }

    @Override
    protected void init() {
        centerX = this.width / 2;
        centerY = this.height / 2;
        rounds.clear();
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            ItemStack stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof SpiritGunItem) {
                var list = SpiritGunItem.getMagazine(stack);
                for (int i = 0; i < list.size(); i++) {
                    ItemStack r = ItemStack.of(list.getCompound(i));
                    if (!r.isEmpty()) rounds.add(r);
                }
                selected = Math.min(SpiritGunItem.getSelected(stack), Math.max(0, rounds.size() - 1));
                break;
            }
        }
    }

    /** 鼠标位置 → 环上的弹下标（-1 = 不在环上）。按角度分区判定，命中范围大 */
    private int hoveredIndex(double mx, double my) {
        int n = rounds.size();
        if (n == 0) return -1;
        double dx = mx - centerX;
        double dy = my - centerY;
        double dist = Math.sqrt(dx * dx + dy * dy);
        // 离中心太近算指着中心（取消），其余按角度就近分区
        if (dist < 24) return -1;
        double deg = Math.toDegrees(Math.atan2(dy, dx));
        // 第 i 个弹在 -90 + 360*i/n 度；把鼠标角度归一化后按就近分区取下标
        double rel = deg + 90.0;
        rel = ((rel % 360.0) + 360.0) % 360.0;
        double step = 360.0 / n;
        return (int) Math.round(rel / step) % n;
    }

    /** 松开呼出键：选定指向的弹并关闭；指着中心松开 = 取消 */
    private void confirm() {
        if (hovered >= 0) {
            selected = hovered;
            GoldWorksNetwork.sendSelectRound(hovered);
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // 半透明暗背景
        gfx.fill(0, 0, this.width, this.height, 0x88000000);

        if (rounds.isEmpty()) {
            gfx.drawCenteredString(this.font, "弹匣是空的，去武器配置台装填术式弹",
                    centerX, centerY - 10, 0xFFAAAA);
            gfx.drawCenteredString(this.font, "松开呼出键关闭",
                    centerX, centerY + 8, 0xFF888888);
            return;
        }

        hovered = hoveredIndex(mouseX, mouseY);

        // 环绕排列弹图标：悬停高亮，当前选中描黄边
        int n = rounds.size();
        for (int i = 0; i < n; i++) {
            double angle = Math.toRadians(-90.0 + 360.0 * i / n);
            int ix = centerX + (int) Math.round(Math.cos(angle) * RADIUS) - 8;
            int iy = centerY + (int) Math.round(Math.sin(angle) * RADIUS) - 8;
            boolean isHover = i == hovered;
            boolean isSel = i == selected;
            if (isHover) {
                gfx.fill(ix - 3, iy - 3, ix + 19, iy + 19, 0xCCFFFFFF);
            } else if (isSel) {
                gfx.fill(ix - 3, iy - 3, ix + 19, iy + 19, 0x80FFD75E);
            } else {
                gfx.fill(ix - 2, iy - 2, ix + 18, iy + 18, 0x66000000);
            }
            gfx.renderItem(rounds.get(i), ix, iy);
            gfx.drawCenteredString(this.font, String.valueOf(i + 1),
                    ix + 8, iy + 20, isHover ? 0xFFFFFF00 : 0xFF999999);
        }

        // 中心信息：悬停预览优先，否则显示当前弹
        ItemStack shown = rounds.get(hovered >= 0 ? hovered : selected);
        String spell = SpellRoundItem.getSpell(shown);
        int color = SpellRoundItem.spellColor(spell);
        gfx.drawCenteredString(this.font, hovered >= 0 ? "松开选定" : "当前术式",
                centerX, centerY - 22, 0xFFCCCCCC);
        gfx.drawCenteredString(this.font, "术式弹·" + SpellRoundItem.displayName(shown),
                centerX, centerY - 8, color);
        var mc = Minecraft.getInstance();
        if (mc.player != null) {
            for (var hand : net.minecraft.world.InteractionHand.values()) {
                ItemStack stack = mc.player.getItemInHand(hand);
                if (stack.getItem() instanceof SpiritGunItem gun) {
                    gfx.drawCenteredString(this.font,
                            "灵能 " + SpiritGunItem.getEnergy(stack) + " / " + SpiritGunItem.maxEnergy(stack),
                            centerX, centerY + 8, 0xFFAAAAAA);
                    break;
                }
            }
        }
        gfx.drawCenteredString(this.font, "长按转动 · 指向弹后松开选定 · 指着中心松开取消",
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
        int n = rounds.size();
        if (n > 0) {
            selected = Math.floorMod(selected + (delta > 0 ? -1 : 1), n);
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

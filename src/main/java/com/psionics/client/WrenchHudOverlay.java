package com.psionics.client;

import com.psionics.item.WrenchItem;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 扳手 HUD 提示：手持扳手、准心对准可配置方块时，
 * 在准星旁显示当前面的模式（梅坎风格），右键前就能看到会改成什么。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class WrenchHudOverlay {

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        // 只挂在准星层之后，每帧画一次
        if (event.getOverlay().id() != VanillaGuiOverlay.CROSSHAIR.id()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.hitResult == null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit)) return;
        if (mc.player.getMainHandItem().getItem() instanceof WrenchItem
                || mc.player.getOffhandItem().getItem() instanceof WrenchItem) {
            // 手里拿着扳手，继续
        } else {
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockEntity be = mc.level.getBlockEntity(pos);
        if (!(be instanceof IWrenchConfigurable cfg)) return;

        // 与扳手点击同一套解析：点在连接短管上时显示短管指向的连接模式
        Direction face = cfg.pickFace(hit.getDirection(), hit.getLocation(), pos);
        int mode = cfg.faceMode(face);

        GuiGraphics gui = event.getGuiGraphics();
        int cx = gui.guiWidth() / 2;
        int cy = gui.guiHeight() / 2;

        // 画在准星右下方，不挡视线：方向白色 + 模式名用对应颜色
        Component faceText = Component.translatable("direction.goldworks." + face.getName())
                .append(Component.literal(": "));
        Component modeText = cfg.modeName(mode);
        int x = cx + 12;
        int y = cy + 12;
        gui.drawString(mc.font, faceText, x, y, 0xFFFFFF, true);
        gui.drawString(mc.font, modeText, x + mc.font.width(faceText), y, modeColor(mode), true);
    }

    /** 模式对应的提示色：双向金 / 输入(抽入)绿 / 输出(抽出)蓝 / 关闭红 */
    public static int modeColor(int mode) {
        return switch (mode) {
            case IWrenchConfigurable.MODE_BOTH -> 0xFFC840;
            case IWrenchConfigurable.MODE_INPUT -> 0x50E860;
            case IWrenchConfigurable.MODE_OUTPUT -> 0x5090FF;
            case IWrenchConfigurable.MODE_NONE -> 0xFF5050;
            default -> 0xFFFFFF;
        };
    }
}

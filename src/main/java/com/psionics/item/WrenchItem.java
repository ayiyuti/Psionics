package com.psionics.item;

import com.psionics.util.IWrenchConfigurable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 扳手（Mek 交互方式）：潜行右键切换点击面的模式，普通右键只查看当前模式不改。
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof IWrenchConfigurable cfg)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            // 点在管道连接短管上时，解析成短管指向的连接方向
            Direction face = cfg.pickFace(ctx.getClickedFace(), ctx.getClickLocation(), pos);
            Player player = ctx.getPlayer();
            if (player == null) return InteractionResult.sidedSuccess(level.isClientSide);
            // 管道未连接的面改了也没有任何效果和外观变化，直接提示，不假装切换
            if (!cfg.isFaceConfigurable(face)) {
                player.displayClientMessage(Component.translatable("msg.goldworks.face_not_connected"), true);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (player.isShiftKeyDown()) {
                // 潜行右键：切换模式（Mek 同款），动作栏提示新模式
                int newMode = cfg.cycleFaceMode(face);
                player.displayClientMessage(Component.translatable("msg.goldworks.conn_changed",
                        cfg.modeName(newMode).copy().withStyle(modeFormatting(newMode))), true);
            } else {
                // 普通右键：只查看当前模式，不改动
                int curMode = cfg.faceMode(face);
                player.displayClientMessage(Component.translatable("msg.goldworks.conn_current",
                        cfg.modeName(curMode).copy().withStyle(modeFormatting(curMode))), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 模式名在聊天提示里的颜色，与连接头/HUD 配色一致：双向金 / 输入(抽入)绿 / 输出(抽出)蓝 / 关闭红 */
    private static ChatFormatting modeFormatting(int mode) {
        return switch (mode) {
            case IWrenchConfigurable.MODE_BOTH -> ChatFormatting.GOLD;
            case IWrenchConfigurable.MODE_INPUT -> ChatFormatting.GREEN;
            case IWrenchConfigurable.MODE_OUTPUT -> ChatFormatting.BLUE;
            case IWrenchConfigurable.MODE_NONE -> ChatFormatting.RED;
            default -> ChatFormatting.WHITE;
        };
    }
}

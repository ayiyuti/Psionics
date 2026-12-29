package com.psionics.client;

import net.minecraft.core.BlockPos;

/**
 * 客户端开书架预设轮盘的小入口：方块代码在客户端分支调用，
 * 避免公共代码直接引用客户端类。
 */
public class BookshelfWheelOpener {

    public static void open(BlockPos pos) {
        net.minecraft.client.Minecraft.getInstance()
                .setScreen(new BookshelfPresetWheelScreen(pos));
    }
}

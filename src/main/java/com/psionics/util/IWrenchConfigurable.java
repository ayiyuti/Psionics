package com.psionics.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * 扳手可调整的方块实体：每个面有一个模式。
 * 机器面：双向 / 输入 / 输出 / 关闭；管道连接面：双向 / 抽入 / 抽出 / 关闭。
 */
public interface IWrenchConfigurable {
    int MODE_BOTH = 0;
    int MODE_INPUT = 1;
    int MODE_OUTPUT = 2;
    int MODE_NONE = 3;

    /** 切换指定面的模式（循环切换），返回新模式 */
    int cycleFaceMode(Direction face);

    /** 读取指定面的模式；side 为 null 时（部分自动化调用方式）按双向处理 */
    int faceMode(Direction side);

    /** 该面是否可配置；管道未连接的面返回 false（改了也没意义），机器默认全部可配 */
    default boolean isFaceConfigurable(Direction face) {
        return true;
    }

    /**
     * 把点击解析成要调整的面。默认就是点到的面；
     * 管道重写：点在连接短管上时，解析成短管指向的方向（朝机器的面贴在机器上点不到）。
     */
    default Direction pickFace(Direction clicked, Vec3 hitLocation, BlockPos pos) {
        return clicked;
    }

    /** 模式的显示名；机器默认用 输入/输出，管道可重写为 抽入/抽出 */
    default Component modeName(int mode) {
        String[] names = {"both", "input", "output", "none"};
        return Component.translatable("mode.goldworks." + names[mode]);
    }
}

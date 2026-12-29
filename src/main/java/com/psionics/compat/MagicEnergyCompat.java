package com.psionics.compat;

import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;

/**
 * 灵能汇聚器的跨模组能量转换（反射软兼容，不引入编译依赖）。
 * 转换比例：通用配置 energyConvertRate，1 点灵能 → N 点目标能量。
 * 目前支持：
 * - 植物魔法（Botania）：实现 ManaReceiver 接口的方块实体（魔力盆、魔力发射器等）
 * - 新生魔艺（Ars Nouveau）：SourceJarTile 魔源罐
 * 后续要接新的魔法模组时，在 tryXxx 里加一个分支即可。
 */
public class MagicEnergyCompat {

    /** 当前生效的通用转化比：1 灵能 = N 点目标能量，读配置 energyConvertRate，未加载时用默认 10 */
    public static double ratio() {
        try {
            return com.psionics.GoldWorksConfig.ENERGY_CONVERT_RATE.get();
        } catch (Throwable ignored) {
            return 10.0;
        }
    }

    private static Class<?> botaniaReceiver;
    private static boolean botaniaChecked = false;

    private static Class<?> arsSourceJar;
    private static boolean arsChecked = false;

    private MagicEnergyCompat() {}

    private static void ensureChecked() {
        if (!botaniaChecked) {
            botaniaChecked = true;
            try {
                botaniaReceiver = Class.forName("vazkii.botania.api.mana.ManaReceiver");
            } catch (Throwable ignored) {
                botaniaReceiver = null;
            }
        }
        if (!arsChecked) {
            arsChecked = true;
            try {
                arsSourceJar = Class.forName("com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile");
            } catch (Throwable ignored) {
                arsSourceJar = null;
            }
        }
    }

    /** 判断方块实体是不是本兼容层支持的魔法存储/接收装置（不充能，只识别） */
    public static boolean isStorage(BlockEntity be) {
        if (be == null) return false;
        ensureChecked();
        return (botaniaReceiver != null && botaniaReceiver.isInstance(be))
                || (arsSourceJar != null && arsSourceJar.isInstance(be));
    }

    /** 尝试把 spirit 点灵能转成目标能量充进 be，返回实际消耗的灵能点数（不支持返回 0） */
    public static int receiveSpirit(BlockEntity be, int spirit) {
        if (be == null || spirit <= 0) return 0;
        ensureChecked();
        Integer used = tryBotania(be, spirit);
        if (used != null) return used;
        used = tryArs(be, spirit);
        return used == null ? 0 : used;
    }

    // ===== 植物魔法：ManaReceiver 接口 =====

    private static Integer tryBotania(BlockEntity be, int spirit) {
        if (!botaniaChecked) {
            botaniaChecked = true;
            try {
                botaniaReceiver = Class.forName("vazkii.botania.api.mana.ManaReceiver");
            } catch (Throwable ignored) {
                botaniaReceiver = null;
            }
        }
        if (botaniaReceiver == null || !botaniaReceiver.isInstance(be)) return null;
        try {
            Method isFull = botaniaReceiver.getMethod("isFull");
            if (!(isFull.invoke(be) instanceof Boolean full) || full) return 0;
            Method receive = botaniaReceiver.getMethod("receiveMana", int.class);
            double rate = ratio();
            if (rate <= 0) return 0;
            int give = (int) Math.min(Integer.MAX_VALUE, spirit * rate);
            if (give <= 0) return 0;
            receive.invoke(be, give);
            return Math.max(1, (int) (give / rate));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // ===== 新生魔艺：SourceJarTile 魔源罐 =====

    private static Integer tryArs(BlockEntity be, int spirit) {
        if (!arsChecked) {
            arsChecked = true;
            try {
                arsSourceJar = Class.forName("com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile");
            } catch (Throwable ignored) {
                arsSourceJar = null;
            }
        }
        if (arsSourceJar == null || !arsSourceJar.isInstance(be)) return null;
        try {
            // 1.20.1 的 AbstractSourceMachine 用 getSource/addSource，不是 getSourceMana/setSourceMana
            Method getCur = arsSourceJar.getMethod("getSource");
            int cur = ((Number) getCur.invoke(be)).intValue();
            int cap = 10000;
            try {
                Method getMax = arsSourceJar.getMethod("getMaxSource");
                cap = ((Number) getMax.invoke(be)).intValue();
            } catch (Throwable ignored) {
                // 没有容量方法就按魔源罐默认 10000 算
            }
            double rate = ratio();
            if (rate <= 0) return 0;
            int want = (int) Math.min(Integer.MAX_VALUE, spirit * rate);
            int given = Math.min(want, Math.max(0, cap - cur));
            if (given <= 0) return 0;
            Method add = arsSourceJar.getMethod("addSource", int.class);
            int newTotal = ((Number) add.invoke(be, given)).intValue();
            int actual = Math.max(0, newTotal - cur);
            return Math.max(1, (int) (actual / rate)); // 按实际充入量折回灵能
        } catch (Throwable ignored) {
            return 0;
        }
    }
}

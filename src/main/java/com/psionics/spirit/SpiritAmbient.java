package com.psionics.spirit;

/**
 * 灵能环境：每个地方都有稳定的"含灵能量"（0-100），为后续魔法线铺路。
 *
 * 能量由世界种子 + 坐标决定（两层价值噪声叠加）：
 * - 大起伏约 96 格：形成"灵气浓郁"和"灵气贫瘠"的区域
 * - 小起伏约 24 格：区域内也有细节变化
 * 纯函数、无状态。世界种子只在服务端可得（原版不发给客户端），
 * 所以由服务端统一计算并推给手持透镜的玩家。
 * 后续魔法玩法（仪式、灵脉引导等）都从这里取数。
 */
public final class SpiritAmbient {

    private SpiritAmbient() {}

    /** 纯函数：由世界种子和坐标算含灵能量（0-100），客户端服务端算法一致 */
    public static int getEnergy(long seed, int x, int z) {
        double fx = x / 96.0;
        double fz = z / 96.0;
        double base = valueNoise(seed, fx, fz);
        double detail = valueNoise(seed + 0x51615EEDL, x / 24.0, z / 24.0);
        // 大起伏占七成，小细节占三成
        double v = base * 0.7 + detail * 0.3;
        return (int) Math.round(v * 100.0);
    }

    /** 能量档位：0 贫瘠 / 1 稀薄 / 2 平和 / 3 浓郁 / 4 充盈 */
    public static int tier(int energy) {
        if (energy < 20) return 0;
        if (energy < 40) return 1;
        if (energy < 60) return 2;
        if (energy < 80) return 3;
        return 4;
    }

    // ===== 二维价值噪声：格点哈希 + 平滑双线性插值 =====

    private static double valueNoise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double tx = smooth(x - x0);
        double tz = smooth(z - z0);
        double a = corner(seed, x0, z0);
        double b = corner(seed, x0 + 1, z0);
        double c = corner(seed, x0, z0 + 1);
        double d = corner(seed, x0 + 1, z0 + 1);
        return lerp(lerp(a, b, tx), lerp(c, d, tx), tz);
    }

    private static double corner(long seed, int x, int z) {
        long h = seed;
        h = h * 0x9E3779B97F4A7C15L + x;
        h = h * 0xBF58476D1CE4E5B9L + z;
        h ^= h >>> 32;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return (h & 0xFFFFFFFFL) / (double) 0xFFFFFFFFL;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}

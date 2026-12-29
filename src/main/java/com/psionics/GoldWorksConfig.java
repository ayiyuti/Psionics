package com.psionics;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 模组配置（config/goldworks-common.toml，游戏内 Mods 列表 → 配置 可改）。
 */
public class GoldWorksConfig {

    public static final ForgeConfigSpec SPEC;

    /** 台座供能时是否同时充能：开启走「供能优先、充能让路」，关闭则供能期间完全不充能 */
    public static final ForgeConfigSpec.BooleanValue PEDESTAL_CHARGE_WHILE_SUPPLY;

    /** 通用能量转化比：1 点灵能换多少点目标能量（灵魂能量/魔力/魔源等），支持小数 */
    public static final ForgeConfigSpec.DoubleValue ENERGY_CONVERT_RATE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("灵能装置设置").push("pedestal");
        PEDESTAL_CHARGE_WHILE_SUPPLY = builder
                .comment("台座一边供能时是否同时充能",
                        "开启：供能优先，充能让路（充能速率随供能负载降低）",
                        "关闭：供能期间完全不充能，供能停止后才继续充")
                .define("pedestalChargeWhileSupply", true);
        builder.pop();
        builder.comment("能量转化").push("convert");
        ENERGY_CONVERT_RATE = builder
                .comment("通用能量转化比：1 点灵能换多少点目标能量",
                        "对诡厄巫法灵魂能量（图腾/方舟）和魔法能量（植物魔法魔力、新生魔艺魔源）统一生效",
                        "默认 10，即 1 灵能 = 10 点目标能量；支持小数，填 0 表示不转化")
                .defineInRange("energyConvertRate", 10.0, 0.0, 1000000.0);
        builder.pop();
        SPEC = builder.build();
    }
}

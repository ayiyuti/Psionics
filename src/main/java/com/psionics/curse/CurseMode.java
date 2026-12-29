package com.psionics.curse;

/** 机器受主人饰品影响的三种状态 */
public enum CurseMode {
    /** 主人不在线或没带穷神之戒：机器正常 */
    NONE,
    /** 带穷神之戒：机器被诅咒，全面变差 */
    CURSED,
    /** 穷神之戒 + 财神符：负面全部翻转为增益 */
    BLESSED
}

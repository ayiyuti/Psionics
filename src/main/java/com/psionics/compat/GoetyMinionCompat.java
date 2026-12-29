package com.psionics.compat;

import net.minecraft.world.entity.Entity;

/**
 * Goety（诡厄巫法）仆从识别：软依赖反射，不引入编译依赖。
 * Goety 1.20.1 所有仆从/爪牙的基类是
 * com.Polarice3.Goety.common.entities.neutral.Owned
 * （Summoned、Minion 等都继承它）。没装 Goety 时一律返回 false。
 */
public final class GoetyMinionCompat {

    private static Class<?> ownedClass;
    private static boolean checked = false;

    private GoetyMinionCompat() {}

    private static boolean ensureChecked() {
        if (!checked) {
            checked = true;
            try {
                ownedClass = Class.forName("com.Polarice3.Goety.common.entities.neutral.Owned");
            } catch (Throwable ignored) {
                ownedClass = null;
            }
        }
        return ownedClass != null;
    }

    /** 实体是不是 Goety 仆从（Owned 及其子类），未装 Goety 返回 false */
    public static boolean isMinion(Entity entity) {
        return entity != null && ensureChecked() && ownedClass.isInstance(entity);
    }
}

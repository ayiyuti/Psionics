package com.psionics.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

/**
 * 铁魔法（Iron's Spells 'n Spellbooks）的反射软兼容。
 * 灵能魔药喝下后通过这里给玩家恢复铁魔法的魔力（mana）。
 *
 * 对接点（1.20.1 版 API，已对照源码核验）：
 * - io.redspace.ironsspellbooks.api.magic.MagicData#getPlayerMagicData(LivingEntity)
 * - MagicData#addMana(float)（内部 setMana 会自动按玩家 MAX_MANA 属性封顶）
 *
 * 反射失败（版本不匹配等）返回 false，调用方静默处理，不影响游戏运行。
 */
public class IronsSpellsCompat {

    private static Class<?> magicDataClass;
    private static Method getPlayerMagicData;
    private static Method addMana;
    private static boolean checked = false;

    private IronsSpellsCompat() {}

    private static boolean ensureChecked() {
        if (checked) return getPlayerMagicData != null;
        checked = true;
        try {
            magicDataClass = Class.forName("io.redspace.ironsspellbooks.api.magic.MagicData");
            getPlayerMagicData = magicDataClass.getMethod("getPlayerMagicData", LivingEntity.class);
            addMana = magicDataClass.getMethod("addMana", float.class);
            return true;
        } catch (Throwable ignored) {
            magicDataClass = null;
            getPlayerMagicData = null;
            addMana = null;
            return false;
        }
    }

    /**
     * 给玩家恢复 amount 点铁魔法魔力（addMana 内部自动按 MAX_MANA 属性封顶）。
     * @return true 表示恢复成功；没装铁魔法或反射失败返回 false
     */
    public static boolean addMana(Player player, float amount) {
        if (player == null || amount <= 0) return false;
        if (!ensureChecked()) return false;
        try {
            Object magicData = getPlayerMagicData.invoke(null, player);
            if (magicData == null) return false;
            addMana.invoke(magicData, amount);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}

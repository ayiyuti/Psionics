package com.psionics.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;

/**
 * 诡厄巫法（Goety）灵魂能量软兼容（反射，不引入编译依赖）。
 * 灵魂能量存在图腾饰品里（根之图腾/灵魂图腾等，实现 ITotem 接口），
 * 能量数值存在物品 NBT 的 Souls / Max Souls 两个键里。
 * 灵魂方舟（Arca）是方块，绑定拥有者玩家；方舟激活后灵魂能量存在
 * 玩家身上（ISoulEnergy 能力），通过 SEHelper 工具类读写。
 * 转换比例：通用配置 energyConvertRate，1 点灵能 → N 点灵魂能量。
 * 没装诡厄巫法时所有方法安全返回 false/0，不产生任何效果。
 */
public class GoetySoulCompat {

    /** 当前生效的通用转化比：1 灵能 = N 点灵魂能量，读配置 energyConvertRate，未加载时用默认 10 */
    public static double convertRate() {
        try {
            return com.psionics.GoldWorksConfig.ENERGY_CONVERT_RATE.get();
        } catch (Throwable ignored) {
            return 10.0;
        }
    }

    private static Class<?> totemClass;
    private static boolean checked = false;

    private static Class<?> arcaBeClass;
    private static boolean arcaChecked = false;

    private static Method mCurrentSouls;
    private static Method mMaximumSouls;
    private static Method mIsFull;
    private static Method mIncreaseSouls;

    private static Method mArcaGetPlayer;       // OwnedBlockEntity.getPlayer() -> Player
    private static Method mPlayerSoulAmount;    // SEHelper.getSoulAmountInt(Player) -> int
    private static Method mPlayerIncreaseSouls; // SEHelper.increaseSouls(Player, int) -> void

    // 灵能方舟绑定用的反射：激活灵魂网络 + 读写方舟指针
    private static Method mGetCapability;   // SEHelper.getCapability(Player) -> ISoulEnergy
    private static Method mSetSEActive;     // SEHelper.setSEActive(Player, boolean) -> void
    private static Method mGetSEActive;     // SEHelper.getSEActive(Player) -> boolean
    private static Method mGetArcaBlockP;   // SEHelper.getArcaBlock(Player) -> BlockPos
    private static Method mSendSEUpdate;    // SEHelper.sendSEUpdatePacket(Player) -> void
    private static Class<?> soulEnergyClass;        // ISoulEnergy
    private static Method mCapSetArcaBlock;         // ISoulEnergy.setArcaBlock(BlockPos) -> void
    private static Method mCapSetArcaBlockDim;      // ISoulEnergy.setArcaBlockDimension(ResourceKey) -> void

    private GoetySoulCompat() {}

    private static boolean ensureChecked() {
        if (!checked) {
            checked = true;
            try {
                totemClass = Class.forName("com.Polarice3.Goety.api.items.magic.ITotem");
                mIsFull = totemClass.getMethod("isFull", ItemStack.class);
                mCurrentSouls = totemClass.getMethod("currentSouls", ItemStack.class);
                mMaximumSouls = totemClass.getMethod("maximumSouls", ItemStack.class);
                mIncreaseSouls = totemClass.getMethod("increaseSouls", ItemStack.class, int.class);
            } catch (Throwable ignored) {
                totemClass = null;
            }
        }
        return totemClass != null;
    }

    /** 灵魂方舟相关反射（与图腾互相独立，方舟缺失不影响图腾充能） */
    private static boolean ensureArcaChecked() {
        if (!arcaChecked) {
            arcaChecked = true;
            try {
                arcaBeClass = Class.forName("com.Polarice3.Goety.common.blocks.entities.ArcaBlockEntity");
                Class<?> seHelper = Class.forName("com.Polarice3.Goety.utils.SEHelper");
                mArcaGetPlayer = arcaBeClass.getMethod("getPlayer");
                mPlayerSoulAmount = seHelper.getMethod("getSoulAmountInt",
                        Class.forName("net.minecraft.world.entity.player.Player"));
                mPlayerIncreaseSouls = seHelper.getMethod("increaseSouls",
                        Class.forName("net.minecraft.world.entity.player.Player"), int.class);
                mGetCapability = seHelper.getMethod("getCapability",
                        Class.forName("net.minecraft.world.entity.player.Player"));
                mSetSEActive = seHelper.getMethod("setSEActive",
                        Class.forName("net.minecraft.world.entity.player.Player"), boolean.class);
                mGetSEActive = seHelper.getMethod("getSEActive",
                        Class.forName("net.minecraft.world.entity.player.Player"));
                mGetArcaBlockP = seHelper.getMethod("getArcaBlock",
                        Class.forName("net.minecraft.world.entity.player.Player"));
                mSendSEUpdate = seHelper.getMethod("sendSEUpdatePacket",
                        Class.forName("net.minecraft.world.entity.player.Player"));
                soulEnergyClass = Class.forName(
                        "com.Polarice3.Goety.common.capabilities.soulenergy.ISoulEnergy");
                mCapSetArcaBlock = soulEnergyClass.getMethod("setArcaBlock",
                        Class.forName("net.minecraft.core.BlockPos"));
                mCapSetArcaBlockDim = soulEnergyClass.getMethod("setArcaBlockDimension",
                        Class.forName("net.minecraft.resources.ResourceKey"));
            } catch (Throwable ignored) {
                arcaBeClass = null;
            }
        }
        return arcaBeClass != null;
    }

    /** 物品是不是诡厄巫法的灵魂图腾（可存灵魂能量的饰品） */
    public static boolean isTotem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return ensureChecked() && totemClass.isInstance(stack.getItem());
    }

    /** 图腾当前灵魂能量，异常或未初始化返回 0 */
    public static int getSouls(ItemStack stack) {
        if (!ensureChecked()) return 0;
        try {
            return ((Number) mCurrentSouls.invoke(null, stack)).intValue();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** 图腾灵魂能量上限，异常返回 0 */
    public static int getMaxSouls(ItemStack stack) {
        if (!ensureChecked()) return 0;
        try {
            return ((Number) mMaximumSouls.invoke(null, stack)).intValue();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** 图腾是否已满 */
    public static boolean isFull(ItemStack stack) {
        if (!ensureChecked()) return false;
        try {
            return mIsFull.invoke(null, stack) instanceof Boolean full && full;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 尝试往图腾里充 souls 点灵魂能量，返回实际充入的点数 */
    public static int addSouls(ItemStack stack, int souls) {
        if (souls <= 0 || !ensureChecked()) return 0;
        try {
            int cur = ((Number) mCurrentSouls.invoke(null, stack)).intValue();
            int max = ((Number) mMaximumSouls.invoke(null, stack)).intValue();
            int actual = Math.min(souls, Math.max(0, max - cur));
            if (actual <= 0) return 0;
            mIncreaseSouls.invoke(null, stack, actual);
            return actual;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** 方块实体是不是灵魂方舟（绑定拥有者玩家的灵魂能量库） */
    public static boolean isArca(BlockEntity be) {
        return be != null && ensureArcaChecked() && arcaBeClass.isInstance(be);
    }

    /** 灵魂方舟是否可用（反射目标齐全） */
    public static boolean hasArcaSupport() {
        return ensureArcaChecked();
    }

    /** 取灵魂方舟的拥有者玩家，不在线或异常返回 null */
    public static Player getArcaPlayer(BlockEntity be) {
        if (!hasArcaSupport()) return null;
        try {
            return (Player) mArcaGetPlayer.invoke(be);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 玩家当前灵魂能量（方舟激活时为身上存储，否则为随身图腾），异常返回 0 */
    public static int getPlayerSouls(Player player) {
        if (!hasArcaSupport() || player == null) return 0;
        try {
            return ((Number) mPlayerSoulAmount.invoke(null, player)).intValue();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** 往玩家灵魂能量库充 souls 点，返回实际充入的点数（按前后差值计算，上限内部处理） */
    public static int addPlayerSouls(Player player, int souls) {
        if (souls <= 0 || !hasArcaSupport() || player == null) return 0;
        try {
            int before = getPlayerSouls(player);
            mPlayerIncreaseSouls.invoke(null, player, souls);
            int after = getPlayerSouls(player);
            int actual = after - before;
            return Math.max(0, actual);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** 玩家灵魂网络是否已激活（放置过方舟） */
    public static boolean isSEActive(Player player) {
        if (!hasArcaSupport() || player == null) return false;
        try {
            return mGetSEActive.invoke(null, player) instanceof Boolean active && active;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 玩家当前绑定的方舟方块坐标，未绑定返回 null */
    public static net.minecraft.core.BlockPos getPlayerArcaBlock(Player player) {
        if (!hasArcaSupport() || player == null) return null;
        try {
            return (net.minecraft.core.BlockPos) mGetArcaBlockP.invoke(null, player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * 绑定灵能方舟：激活玩家灵魂网络，并把方舟指针指向这个方块。
     * 镜像诡厄原版 ArcaBlock 放置逻辑（setSEActive + setArcaBlock + setArcaBlockDimension），
     * 但不设复活点（setArcaRevivePos 不碰，方舟本身没有复活能量）。
     */
    public static boolean bindArca(net.minecraft.server.level.ServerLevel level, Player player,
                                   net.minecraft.core.BlockPos pos) {
        if (!hasArcaSupport() || player == null || pos == null) return false;
        try {
            mSetSEActive.invoke(null, player, true);
            Object cap = mGetCapability.invoke(null, player);
            if (cap != null) {
                mCapSetArcaBlock.invoke(cap, pos);
                mCapSetArcaBlockDim.invoke(cap, level.dimension());
            }
            mSendSEUpdate.invoke(null, player);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 解绑灵能方舟：仅当玩家指针正指向这个方块时，关闭灵魂网络并清掉指针。
     * setArcaBlock(null) 在部分诡厄版本可能 NPE，整体 try/catch 兜底，
     * 就算清指针失败也会先关掉激活状态。
     */
    public static boolean unbindArca(Player player, net.minecraft.core.BlockPos pos) {
        if (!hasArcaSupport() || player == null || pos == null) return false;
        try {
            Object cur = mGetArcaBlockP.invoke(null, player);
            if (!(cur instanceof net.minecraft.core.BlockPos curPos) || !curPos.equals(pos)) return false;
            mSetSEActive.invoke(null, player, false);
            try {
                Object cap = mGetCapability.invoke(null, player);
                if (cap != null) {
                    mCapSetArcaBlock.invoke(cap, new Object[]{null});
                    mCapSetArcaBlockDim.invoke(cap, new Object[]{null});
                }
            } catch (Throwable ignored) {
                // 指针清理失败不影响激活状态关闭
            }
            mSendSEUpdate.invoke(null, player);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}

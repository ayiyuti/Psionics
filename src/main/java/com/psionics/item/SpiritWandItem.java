package com.psionics.item;

import com.psionics.GoldWorks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 灵能权杖：引导灵气的工具 + 单格弹匣的便携施法器。
 * - 右键台座/聚合台/注入器等方块：各方块自己处理（切充能模式等）；
 * - 手持术式弹右键空气：装进权杖弹匣格（只有 1 格，已有弹则旧弹回背包）；
 * - 右键空气：发射弹匣里的那一发（弹不消耗，耗权杖灵能，走枪的开火引擎）；
 * - 潜行 + 右键：从背包抽充能灵能石板充能。
 *
 * 弹匣存在 NBT "Round"（单个 CompoundTag），灵能复用 "Energy"。
 */
public class SpiritWandItem extends Item {

    /** 权杖弹匣格数：只有 1 格 */
    public static final int MAG_SIZE = 1;
    /** 权杖灵能上限（与枪无插件档一致） */
    public static final int CAPACITY = 1000;
    /** 能量自然回复：每秒回 1 点 */
    public static final int REGEN_PER_SECOND = 1;

    /** 模式：发射术式弹（右键空气发射） */
    public static final int MODE_FIRE = 0;
    /** 模式：装置状态更换（右键要切换状态的装置，目前为灵能台座） */
    public static final int MODE_DEVICE = 1;
    /** 模式：设备连接（右键要连接的装置，目前为台座与注入石板） */
    public static final int MODE_LINK = 2;

    /** 权杖当前模式（NBT "Mode"，默认发射） */
    public static int getMode(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        return tag == null ? MODE_FIRE : tag.getInt("Mode");
    }

    /** 设置权杖模式 */
    public static void setMode(ItemStack wand, int mode) {
        wand.getOrCreateTag().putInt("Mode", mode);
    }

    /** 模式显示名 */
    public static String modeName(int mode) {
        return switch (mode) {
            case MODE_DEVICE -> "装置状态更换";
            case MODE_LINK -> "设备连接";
            default -> "发射术式弹";
        };
    }

    public SpiritWandItem(Properties props) {
        super(props);
    }

    // ===== 点对点绑定（注入石板用）=====

    /** 权杖当前选中的台座（未选中返回 null） */
    @Nullable
    public static BlockPos getBindTarget(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag == null || !tag.contains("BindX")) return null;
        return new BlockPos(tag.getInt("BindX"), tag.getInt("BindY"), tag.getInt("BindZ"));
    }

    /** 权杖记住选中的台座 */
    public static void setBindTarget(ItemStack wand, BlockPos pos) {
        CompoundTag tag = wand.getOrCreateTag();
        tag.putInt("BindX", pos.getX());
        tag.putInt("BindY", pos.getY());
        tag.putInt("BindZ", pos.getZ());
    }

    /** 清除权杖选中的台座 */
    public static void clearBindTarget(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag != null) {
            tag.remove("BindX");
            tag.remove("BindY");
            tag.remove("BindZ");
        }
    }

    // ===== 发射器两步绑定（仿植物魔法魔力发射器）=====

    /** 待绑定发射器坐标（null = 没有进行中的绑定） */
    @Nullable
    public static BlockPos getPendingEmitter(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag == null || !tag.contains("LinkEmX")) return null;
        return new BlockPos(tag.getInt("LinkEmX"), tag.getInt("LinkEmY"), tag.getInt("LinkEmZ"));
    }

    /** 记录待绑定的发射器（开始绑定） */
    public static void setPendingEmitter(ItemStack wand, BlockPos pos) {
        CompoundTag tag = wand.getOrCreateTag();
        tag.putInt("LinkEmX", pos.getX());
        tag.putInt("LinkEmY", pos.getY());
        tag.putInt("LinkEmZ", pos.getZ());
    }

    /** 清除待绑定发射器（绑定完成或取消） */
    public static void clearPendingEmitter(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag != null) {
            tag.remove("LinkEmX");
            tag.remove("LinkEmY");
            tag.remove("LinkEmZ");
        }
    }

    // ===== 能量自然回复 =====

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slot, boolean selected) {
        // 服务端每秒回 1 点灵能，客户端不重复计
        if (!level.isClientSide && level.getGameTime() % 20L == 0L) {
            int energy = SpiritGunItem.getEnergy(stack);
            if (energy < CAPACITY) {
                SpiritGunItem.setEnergy(stack, Math.min(CAPACITY, energy + REGEN_PER_SECOND));
            }
        }
    }

    // ===== 单格弹匣 =====

    /** 弹匣里那一发弹（空格返回 EMPTY） */
    public static ItemStack getRound(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag == null || !tag.contains("Round")) return ItemStack.EMPTY;
        return ItemStack.of(tag.getCompound("Round"));
    }

    /** 把一发弹放进弹匣格（覆盖旧弹，调用方负责旧弹去向） */
    public static void setRound(ItemStack wand, ItemStack round) {
        CompoundTag t = new CompoundTag();
        round.save(t);
        wand.getOrCreateTag().put("Round", t);
    }

    /** 取出弹匣里的弹（清空弹匣格） */
    public static void clearRound(ItemStack wand) {
        CompoundTag tag = wand.getTag();
        if (tag != null) tag.remove("Round");
    }

    /**
     * 两步绑定的完成步骤：设备连接模式下有待绑定发射器时，
     * 右键任意目标方块即完成绑定（发射器转向目标并朝它发射）。
     * 台座/注入石板等装置自己的权杖交互在各方块 use() 里优先处理，不受影响。
     */
    @Override
    public net.minecraft.world.InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        ItemStack wand = ctx.getItemInHand();
        Player player = ctx.getPlayer();
        if (player == null || getMode(wand) != MODE_LINK) return net.minecraft.world.InteractionResult.PASS;

        BlockPos emPos = getPendingEmitter(wand);
        if (emPos == null) return net.minecraft.world.InteractionResult.PASS;

        if (level.getBlockEntity(emPos) instanceof com.psionics.blockentity.SpellEmitterBlockEntity emitter) {
            if (emPos.equals(ctx.getClickedPos())) {
                // 又点了同一台发射器：保持待绑定状态，等玩家选目标
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal(
                            "已选中这台发射器，再右键其他方块完成绑定"), true);
                }
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            if (!level.isClientSide) {
                emitter.bindTo(ctx.getClickedPos(), level);
                clearPendingEmitter(wand);
                level.playSound(null, emPos.getX(), emPos.getY(), emPos.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.8F);
                player.displayClientMessage(Component.literal(String.format(
                        "绑定完成：发射器已对准 (%d, %d, %d)，红石触发后朝它发射",
                        ctx.getClickedPos().getX(), ctx.getClickedPos().getY(), ctx.getClickedPos().getZ())), true);
            }
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        // 待绑定的是多相中继器：两步绑定，每次追加一个目标（最多 3 个）
        if (level.getBlockEntity(emPos) instanceof com.psionics.blockentity.SpellRelayMultiBlockEntity relay) {
            if (emPos.equals(ctx.getClickedPos())) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal(
                            "已选中这台多相中继器，再右键其他方块追加目标"), true);
                }
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            if (!level.isClientSide) {
                var result = relay.toggleBinding(ctx.getClickedPos(), level);
                clearPendingEmitter(wand);
                if (result == com.psionics.blockentity.SpellRelayMultiBlockEntity.BindResult.FULL) {
                    player.displayClientMessage(Component.literal(String.format(
                            "绑定失败：(%d, %d, %d) 没绑上——最多 %d 个目标，潜行右键中继器可清除全部",
                            ctx.getClickedPos().getX(), ctx.getClickedPos().getY(), ctx.getClickedPos().getZ(),
                            com.psionics.blockentity.SpellRelayMultiBlockEntity.MAX_TARGETS)), true);
                } else {
                    level.playSound(null, emPos.getX(), emPos.getY(), emPos.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.8F);
                    if (result == com.psionics.blockentity.SpellRelayMultiBlockEntity.BindResult.REMOVED) {
                        player.displayClientMessage(Component.literal(String.format(
                                "已解绑目标 (%d, %d, %d)，剩余 %d/%d 个",
                                ctx.getClickedPos().getX(), ctx.getClickedPos().getY(), ctx.getClickedPos().getZ(),
                                relay.getTargetCount(), com.psionics.blockentity.SpellRelayMultiBlockEntity.MAX_TARGETS)), true);
                    } else {
                        player.displayClientMessage(Component.literal(String.format(
                                "绑定完成：多相中继器新增目标 (%d, %d, %d)，当前 %d/%d 个，光束会同时朝它们续射",
                                ctx.getClickedPos().getX(), ctx.getClickedPos().getY(), ctx.getClickedPos().getZ(),
                                relay.getTargetCount(), com.psionics.blockentity.SpellRelayMultiBlockEntity.MAX_TARGETS)), true);
                    }
                }
            }
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        // 待绑定的是术式中继器：同款两步绑定
        if (level.getBlockEntity(emPos) instanceof com.psionics.blockentity.SpellRelayBlockEntity relay) {
            if (emPos.equals(ctx.getClickedPos())) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.literal(
                            "已选中这台中继器，再右键其他方块完成绑定"), true);
                }
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            if (!level.isClientSide) {
                relay.bindTo(ctx.getClickedPos(), level);
                clearPendingEmitter(wand);
                level.playSound(null, emPos.getX(), emPos.getY(), emPos.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.8F);
                player.displayClientMessage(Component.literal(String.format(
                        "绑定完成：中继器已对准 (%d, %d, %d)，光束会朝它续射",
                        ctx.getClickedPos().getX(), ctx.getClickedPos().getY(), ctx.getClickedPos().getZ())), true);
            }
            return net.minecraft.world.InteractionResult.CONSUME;
        }
        // 待绑定的设备已不存在：取消绑定
        clearPendingEmitter(wand);
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("设备已不在了，绑定取消"), true);
        }
        return net.minecraft.world.InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        // 手持术式弹：装填（仅 1 格，已有弹则旧弹回背包）——任何模式下都可用
        if (other.getItem() == GoldWorks.SPELL_ROUND.get()) {
            if (!level.isClientSide) {
                ItemStack old = getRound(wand);
                if (!old.isEmpty()) {
                    if (!player.getInventory().add(old)) player.drop(old, false);
                }
                setRound(wand, other);
                other.shrink(1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
                player.displayClientMessage(Component.literal(
                        "权杖装填：" + SpellRoundItem.displayName(other)), true);
            }
            return InteractionResultHolder.sidedSuccess(wand, level.isClientSide);
        }

        // 背包中 Tab/Shift + 右键卸弹已移除：改在武器配置台把权杖放上去取弹

        // 潜行 + 右键：从背包抽充能石板充能
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int before = SpiritGunItem.getEnergy(wand);
                int drawn = SpiritGunItem.drawEnergyFromSlates(player, CAPACITY - before, wand);
                if (drawn > 0) {
                    SpiritGunItem.setEnergy(wand, before + drawn);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.9F);
                    boolean blood = wand.getTag() != null && wand.getTag().getBoolean("BloodTint");
                    player.displayClientMessage(Component.literal(
                            (blood ? "充入血灵能 +" : "充入灵能 +") + drawn
                                    + "（" + SpiritGunItem.getEnergy(wand) + "/" + CAPACITY + "）"), true);
                } else {
                    player.displayClientMessage(Component.literal(
                            "背包里没有充能的灵能石板"), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(wand, level.isClientSide);
        }

        // 右键空气：按模式分支
        if (!level.isClientSide) {
            int mode = getMode(wand);
            if (mode == MODE_FIRE) {
                // 发射模式：发射弹匣里的那一发
                ItemStack round = getRound(wand);
                if (round.isEmpty()) {
                    player.displayClientMessage(Component.literal("权杖弹匣空了，手持术式弹右键装填"), true);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
                    return InteractionResultHolder.fail(wand);
                }
                return SpiritGunItem.fireRound(level, player, wand, round, this);
            }
            // 装置状态 / 设备连接模式：提示去右键对应方块
            player.displayClientMessage(Component.literal(
                    mode == MODE_DEVICE ? "装置状态模式：右键要切换状态的装置"
                            : "设备连接模式：右键要连接的装置"), true);
        }
        return InteractionResultHolder.sidedSuccess(wand, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.goldworks.spirit_wand.desc1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("item.goldworks.spirit_wand.desc2").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("模式: " + modeName(getMode(stack)) + "（R 键长按呼出轮盘切换）")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        ItemStack round = getRound(stack);
        tip.add(Component.literal("弹匣: " + (round.isEmpty() ? "空" : SpellRoundItem.displayName(round)) + " / " + MAG_SIZE)
                .withStyle(round.isEmpty() ? ChatFormatting.GRAY : ChatFormatting.AQUA));
        boolean wandBlood = stack.getTag() != null && stack.getTag().getBoolean("BloodTint");
        tip.add(Component.literal((wandBlood ? "血灵能: " : "灵能: ")
                + SpiritGunItem.getEnergy(stack) + " / " + CAPACITY)
                .withStyle(wandBlood ? ChatFormatting.DARK_RED : ChatFormatting.GRAY));
    }
}

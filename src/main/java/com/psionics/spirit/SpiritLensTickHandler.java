package com.psionics.spirit;

import com.psionics.GoldWorks;
import com.psionics.item.SpiritLensItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 灵能透镜心跳：每 20 tick（1 秒）检查玩家是否手持透镜，
 * 是就把当前环境的含灵能量推到物品栏上方（动作栏）。
 * 世界种子只有服务端有，所以由服务端计算、服务端推送。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpiritLensTickHandler {

    private static final String[] TIER_KEYS = {
            "spirit.goldworks.tier_barren",
            "spirit.goldworks.tier_thin",
            "spirit.goldworks.tier_normal",
            "spirit.goldworks.tier_rich",
            "spirit.goldworks.tier_abundant"
    };

    private static final ChatFormatting[] TIER_COLORS = {
            ChatFormatting.GRAY,       // 贫瘠
            ChatFormatting.GREEN,      // 稀薄
            ChatFormatting.AQUA,       // 平和
            ChatFormatting.GOLD,       // 浓郁
            ChatFormatting.LIGHT_PURPLE // 充盈
    };

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;
        if (player.tickCount % 20 != 0) return;

        boolean held = player.getMainHandItem().getItem() instanceof SpiritLensItem
                || player.getOffhandItem().getItem() instanceof SpiritLensItem;
        if (!held) return;
        if (player.level().getServer() == null) return;

        // 实际环境灵能 = 基础噪声 + 扩散核心加成 + 台座提升 - 充能消耗（可突破 100）
        int energy = com.psionics.spirit.SpiritAmbientState.effectiveEnergy(
                (ServerLevel) player.level(), player.blockPosition().getX(), player.blockPosition().getZ());
        int tier = SpiritAmbient.tier(energy);

        // 明细：核心加成 / 台座提升 / 充能消耗，方便玩家核对每部分有没有生效
        int coreBonus = com.psionics.spirit.SpiritDiffusion.bonusAt((ServerLevel) player.level(), player.blockPosition());
        com.psionics.spirit.SpiritAmbientState state = com.psionics.spirit.SpiritAmbientState.get((ServerLevel) player.level());
        int boost = state == null ? 0 : (int) state.boostAt(player.blockPosition().getX(), player.blockPosition().getZ());
        int drain = state == null ? 0 : (int) state.drainAt(player.blockPosition().getX(), player.blockPosition().getZ());

        StringBuilder detail = new StringBuilder();
        if (coreBonus > 0) detail.append(" · 核心+").append(coreBonus);
        if (boost > 0) detail.append(" · 提升+").append((int) boost);
        if (drain > 0) detail.append(" · 消耗-").append((int) drain);

        // 血灵之森：透镜看到的是血灵能（红色显示，红色粒子）；其他群系看不到血灵能
        boolean inBloodForest = player.level().getBiome(player.blockPosition())
                .is(new net.minecraft.resources.ResourceLocation("goldworks", "blood_spirit_forest"));
        net.minecraft.network.chat.MutableComponent msg;
        if (inBloodForest) {
            msg = Component.literal("血灵能: " + energy + " / 100 · ")
                    .append(Component.translatable(TIER_KEYS[tier]).withStyle(ChatFormatting.DARK_RED))
                    .append(Component.literal(detail.toString()));
        } else {
            msg = Component.literal("含灵能量: " + energy + " / 100 · ")
                    .append(Component.translatable(TIER_KEYS[tier]).withStyle(TIER_COLORS[tier]))
                    .append(Component.literal(detail.toString()));
        }

        // 透镜对准台座：追加血灵石板改地进度（一眼看清转化到哪了、卡在哪一步）
        net.minecraft.world.phys.HitResult hit = player.pick(6.0D, 1.0F, false);
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            net.minecraft.core.BlockPos hitPos = ((net.minecraft.world.phys.BlockHitResult) hit).getBlockPos();
            if (player.level().getBlockEntity(hitPos) instanceof com.psionics.blockentity.SpiritPedestalBlockEntity pedestal) {
                net.minecraft.network.chat.Component conv = pedestal.conversionStatus();
                if (conv != null) {
                    msg = msg.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                            .append(conv);
                }
            }
        }

        player.displayClientMessage(msg, true);

        // 灵气粒子：手持透镜时灵气从天而降，数量随含灵能量增加（贫瘠 1 个 ~ 充盈 6 个/秒）
        if (player.level() instanceof ServerLevel serverLevel) {
            int count = 1 + energy / 20;
            if (inBloodForest) {
                // 血灵之森：红色血灵粒子
                serverLevel.sendParticles(
                        new net.minecraft.core.particles.DustParticleOptions(
                                new org.joml.Vector3f(1.0F, 0.08F, 0.08F), 1.0F),
                        player.getX(), player.getY() + 7.0, player.getZ(),
                        count, 8.0, 2.0, 8.0, 0.0);
            } else {
                serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                        player.getX(), player.getY() + 7.0, player.getZ(),
                        count, 8.0, 2.0, 8.0, 0.0);
            }
        }

        // 把能量值同步到客户端，供右上角药剂式长条 HUD 显示
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.psionics.network.GoldWorksNetwork.sendEnergy(serverPlayer, energy);
        }
    }
}

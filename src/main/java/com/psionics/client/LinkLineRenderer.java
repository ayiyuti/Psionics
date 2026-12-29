package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritInjectorBlockEntity;
import com.psionics.item.SpiritWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.ArrayList;
import java.util.List;

/**
 * 手持灵能权杖时，画出注入石板与所连台座之间的蓝色细线。
 * 每秒扫描一次周围 16 格的注入石板（绑定信息随方块数据同步到客户端），
 * 台座顶面 → 注入石板各画一条蓝线；不持权杖时不画。
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class LinkLineRenderer {

    private static final int SCAN_RADIUS = 16;

    private record Link(BlockPos injector, BlockPos pedestal) {}

    private record EmitterLink(BlockPos emitter, BlockPos target) {}

    /** 中继器 → 绑定目标（目标为绝对坐标，按方块形状中心计算） */
    private record RelayLink(BlockPos relay, Vec3 target) {}

    private static final List<Link> links = new ArrayList<>();
    private static final List<EmitterLink> emitterLinks = new ArrayList<>();
    private static final List<RelayLink> relayLinks = new ArrayList<>();
    private static long lastScanTick = -1;

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        boolean holdingWand =
                mc.player.getMainHandItem().getItem() instanceof SpiritWandItem
                        || mc.player.getOffhandItem().getItem() instanceof SpiritWandItem;
        if (!holdingWand) {
            if (!links.isEmpty()) links.clear();
            if (!emitterLinks.isEmpty()) emitterLinks.clear();
            if (!relayLinks.isEmpty()) relayLinks.clear();
            return;
        }

        // 每秒扫描一次周围的注入石板、发射器与中继器
        long now = mc.level.getGameTime();
        if (now != lastScanTick) {
            lastScanTick = now;
            links.clear();
            emitterLinks.clear();
            relayLinks.clear();
            BlockPos center = mc.player.blockPosition();
            BlockPos min = center.offset(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS);
            BlockPos max = center.offset(SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS);
            for (BlockPos p : BlockPos.betweenClosed(min, max)) {
                if (mc.level.getBlockEntity(p) instanceof SpiritInjectorBlockEntity inj) {
                    BlockPos ped = inj.getBoundPedestal();
                    if (ped != null) {
                        links.add(new Link(p.immutable(), ped.immutable()));
                    }
                } else if (mc.level.getBlockEntity(p) instanceof com.psionics.blockentity.SpellEmitterBlockEntity em) {
                    BlockPos target = em.getBoundPos();
                    if (target != null) {
                        emitterLinks.add(new EmitterLink(p.immutable(), target.immutable()));
                    }
                } else if (mc.level.getBlockEntity(p) instanceof com.psionics.blockentity.SpellRelayBlockEntity relay) {
                    Vec3 aim = relay.getAimTarget();
                    if (aim != null) {
                        relayLinks.add(new RelayLink(p.immutable(), aim));
                    }
                } else if (mc.level.getBlockEntity(p) instanceof com.psionics.blockentity.SpellRelayMultiBlockEntity multi) {
                    // 多相中继器：每个绑定目标各画一条连线
                    for (Vec3 aim : multi.getAimTargets()) {
                        relayLinks.add(new RelayLink(p.immutable(), aim));
                    }
                }
            }
        }
        if (links.isEmpty() && emitterLinks.isEmpty() && relayLinks.isEmpty()) return;

        PoseStack pose = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);

        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RenderType.lines());
        Matrix4f mat = pose.last().pose();

        for (Link link : links) {
            double x1 = link.pedestal().getX() + 0.5, y1 = link.pedestal().getY() + 0.9, z1 = link.pedestal().getZ() + 0.5;
            double x2 = link.injector().getX() + 0.5, y2 = link.injector().getY() + 0.4, z2 = link.injector().getZ() + 0.5;
            drawLine(consumer, mat, x1, y1, z1, x2, y2, z2, 0.35F, 0.65F, 1.0F, 0.9F);
        }
        // 发射器 → 绑定目标：绿色连线
        for (EmitterLink link : emitterLinks) {
            double x1 = link.emitter().getX() + 0.5, y1 = link.emitter().getY() + 0.5, z1 = link.emitter().getZ() + 0.5;
            double x2 = link.target().getX() + 0.5, y2 = link.target().getY() + 0.5, z2 = link.target().getZ() + 0.5;
            drawLine(consumer, mat, x1, y1, z1, x2, y2, z2, 0.3F, 1.0F, 0.45F, 0.9F);
        }
        // 中继器 → 绑定目标：同款绿色连线（终点为已算好的绝对坐标）
        for (RelayLink link : relayLinks) {
            double x1 = link.relay().getX() + 0.5, y1 = link.relay().getY() + 0.5, z1 = link.relay().getZ() + 0.5;
            drawLine(consumer, mat, x1, y1, z1, link.target().x, link.target().y, link.target().z,
                    0.3F, 1.0F, 0.45F, 0.9F);
        }
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    private static void drawLine(VertexConsumer c, Matrix4f mat,
                                 double x1, double y1, double z1,
                                 double x2, double y2, double z2,
                                 float r, float g, float b, float a) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        float nx = (float) (dx / len), ny = (float) (dy / len), nz = (float) (dz / len);
        int ir = (int) (r * 255), ig = (int) (g * 255), ib = (int) (b * 255), ia = (int) (a * 255);
        c.vertex(mat, (float) x1, (float) y1, (float) z1).color(ir, ig, ib, ia).normal(nx, ny, nz).endVertex();
        c.vertex(mat, (float) x2, (float) y2, (float) z2).color(ir, ig, ib, ia).normal(nx, ny, nz).endVertex();
    }
}

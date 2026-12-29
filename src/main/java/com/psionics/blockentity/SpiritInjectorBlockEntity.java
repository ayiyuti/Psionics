package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.SpiritInjectorBlock;
import com.psionics.block.SpiritVeinBlock;
import com.psionics.item.SpiritSlateItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 灵脉注入石板 BE：权杖点对点绑定台座（潜行+右键台座选中，再右键注入石板），
 * 消耗台座石板灵能，条件满足时把下方 3x3 的九格充盈灵脉（或同种矿石）一次性消耗，
 * 在正下方结出一个涌泉原胚。
 */
public class SpiritInjectorBlockEntity extends BlockEntity {

    /** 每转化一格消耗的台座石板灵能 */
    public static final int ENERGY_PER_BLOCK = 500;
    /** 转化间隔（tick） */
    public static final int CONVERT_INTERVAL = 100;

    private int cooldown = 0;
    private BlockPos boundPedestal = null;

    public SpiritInjectorBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_INJECTOR_BE.get(), pos, state);
    }

    public BlockPos getBoundPedestal() {
        return boundPedestal;
    }

    /** 当前转化冷却（供 Jade 显示进度） */
    public int getCooldown() {
        return cooldown;
    }

    /** 下方 3x3 当前是否满足转化条件（供 Jade 显示） */
    public boolean isConvertible(Level lvl) {
        return hasConvertible(lvl);
    }

    /**
     * 权杖右键：点对点连接。
     * 权杖已选定台座（蹲下+右键台座开始连接）→ 连接为该台座，可覆盖旧连接，叮一声提示成功；
     * 权杖未选定台座 → 已连接时解绑，未连接时显示状态。
     * 一对一：一个注入石板只连一个台座；一对多：同一个台座可被多个注入石板连接。
     */
    public void toggleBinding(Player player, ItemStack wand) {
        if (level == null || level.isClientSide) return;
        showStatus(player);
        BlockPos target = com.psionics.item.SpiritWandItem.getBindTarget(wand);
        if (target != null) {
            if (!(level.getBlockEntity(target) instanceof SpiritPedestalBlockEntity)) {
                player.displayClientMessage(Component.literal(
                        "权杖选中的位置没有灵能台座了，重新选择台座开始连接"), true);
                com.psionics.item.SpiritWandItem.clearBindTarget(wand);
                return;
            }
            boundPedestal = target;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            syncBindingToClients();
            com.psionics.item.SpiritWandItem.clearBindTarget(wand);
            level.playSound(null, worldPosition,
                    net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.8F);
            player.displayClientMessage(Component.literal(String.format(
                    "连接成功：已连接台座（%d,%d,%d）", target.getX(), target.getY(), target.getZ())), true);
            return;
        }
        if (boundPedestal != null) {
            player.displayClientMessage(Component.literal("已解除连接"), true);
            boundPedestal = null;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            syncBindingToClients();
        }
    }

    /**
     * 绑定变化后显式把 BE 数据包发给追踪玩家：
     * 同状态 sendBlockUpdated 在客户端会被短路，客户端 BE 拿不到新 NBT，
     * 蓝色连接线只有重进地图（区块重载）才刷新；直接发包可即时更新。
     */
    private void syncBindingToClients() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        ClientboundBlockEntityDataPacket packet =
                ClientboundBlockEntityDataPacket.create(this);
        for (ServerPlayer p : serverLevel.getChunkSource().chunkMap
                .getPlayers(new ChunkPos(worldPosition), false)) {
            p.connection.send(packet);
        }
    }

    /** 诊断：向玩家报告绑定状态、台座灵能和下方 3x3 的方块构成 */
    public void showStatus(Player player) {
        if (boundPedestal == null) {
            player.displayClientMessage(Component.literal("状态：未绑定台座"), false);
        } else {
            SpiritPedestalBlockEntity pedestal = validPedestal();
            if (pedestal == null) {
                player.displayClientMessage(Component.literal("状态：已绑定台座，但石板缺失或灵能为 0"), false);
            } else {
                player.displayClientMessage(Component.literal(String.format("状态：已绑定台座，石板灵能 %d",
                        SpiritSlateItem.getCharge(pedestal.getSlate()))), false);
            }
        }
        BlockPos center = worldPosition.below();
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockState s = level.getBlockState(center.offset(dx, 0, dz));
                ResourceLocation key = ForgeRegistries.BLOCKS.getKey(s.getBlock());
                String name = key == null ? s.getBlock().toString() : key.toString();
                if (s.getBlock() instanceof SpiritVeinBlock) {
                    int ab = s.getValue(SpiritVeinBlock.ABUNDANCE);
                    name += "（灵脉·" + (ab == 2 ? "充盈" : ab == 1 ? "普通" : "贫瘠") + "）";
                }
                counts.merge(name, 1, Integer::sum);
            }
        }
        player.displayClientMessage(Component.literal("下方 3x3 构成："), false);
        counts.forEach((name, count) -> player.displayClientMessage(
                Component.literal("  " + name + " x" + count), false));
        player.displayClientMessage(Component.literal(hasConvertible(level)
                ? "转化条件：已满足" : "转化条件：未满足（需九格同种矿石或九格充盈灵脉）"), false);
    }

    /** 绑定的台座是否可用，可用时返回其 BE */
    private SpiritPedestalBlockEntity validPedestal() {
        if (boundPedestal == null || level == null) return null;
        if (!(level.getBlockEntity(boundPedestal) instanceof SpiritPedestalBlockEntity pedestal)) return null;
        ItemStack slate = pedestal.getSlate();
        if (slate.isEmpty() || SpiritSlateItem.getCharge(slate) <= 0) return null;
        return pedestal;
    }

    /**
     * 检查下方 3x3 是否满足转化条件；true = 满足。
     * 模式A：九格全是充盈灵脉；模式B：九格是同一种其他模组/原版矿石。
     */
    private boolean hasConvertible(Level lvl) {
        BlockPos center = worldPosition.below();
        BlockState first = lvl.getBlockState(center);
        boolean allVein = true;
        boolean allSameOre = first.getBlock() instanceof SpiritVeinBlock
                ? false // 灵脉走模式A，单独判断
                : isForeignOre(first);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockState s = lvl.getBlockState(center.offset(dx, 0, dz));
                if (s.getBlock() instanceof SpiritVeinBlock) {
                    if (s.getValue(SpiritVeinBlock.ABUNDANCE) != 2) allVein = false;
                    allSameOre = false;
                } else if (isForeignOre(s)) {
                    allVein = false;
                    if (s.getBlock() != first.getBlock()) allSameOre = false;
                } else {
                    allVein = false;
                    allSameOre = false;
                }
            }
        }
        return allVein || allSameOre;
    }

    /** 是否为其他模组/原版的矿石方块（注册名路径含 ore，排除本模组） */
    private boolean isForeignOre(BlockState state) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return key != null && !key.getNamespace().equals(GoldWorks.MODID)
                && key.getPath().contains("ore");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritInjectorBlockEntity be) {
        // 先判定是否真正具备工作条件：已绑定 + 台座可用 + 条件满足 + 灵能足够整单
        SpiritPedestalBlockEntity pedestal = be.validPedestal();
        boolean ready = pedestal != null && be.hasConvertible(level)
                && SpiritSlateItem.getCharge(pedestal.getSlate()) >= ENERGY_PER_BLOCK * 9;
        if (!ready) {
            // 条件不满足时不推进冷却（Jade 进度条保持 0），也不发工作粒子
            be.cooldown = 0;
            return;
        }

        // 粒子特效：真正工作时，从台座到注入石板发灵气光点
        if (level instanceof ServerLevel serverLevel && level.getGameTime() % 10 == 0) {
            be.spawnWorkParticles(serverLevel, pos);
        }
        if (++be.cooldown < CONVERT_INTERVAL) return;
        be.cooldown = 0;

        // 九格矿石一次性消耗，正下方结出一个原胚；灵能不够整单不转
        ItemStack slate = pedestal.getSlate();
        int charge = SpiritSlateItem.getCharge(slate);
        int totalCost = ENERGY_PER_BLOCK * 9;
        if (charge < totalCost) return;
        SpiritSlateItem.setCharge(slate, charge - totalCost);
        pedestal.setChanged();

        BlockPos center = pos.below();
        BlockState source = level.getBlockState(center);
        boolean isVein = source.getBlock() instanceof SpiritVeinBlock;
        int abundance = isVein ? source.getValue(SpiritVeinBlock.ABUNDANCE) : 0;
        ResourceLocation sourceId = ForgeRegistries.BLOCKS.getKey(source.getBlock());
        if (sourceId == null) return;

        // 周围八格消耗掉（清空），中心格变成涌泉原胚
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                level.removeBlock(center.offset(dx, 0, dz), false);
            }
        }
        level.setBlock(center, GoldWorks.SPRING_EMBRYO.get().defaultBlockState(), 3);
        if (level.getBlockEntity(center) instanceof SpringEmbryoBlockEntity embryo) {
            embryo.setSource(sourceId.toString(), isVein, abundance);
        }
        be.setChanged();
    }

    /** 工作中时沿台座→注入石板的连线发灵气光点 */
    private void spawnWorkParticles(ServerLevel level, BlockPos pos) {
        if (boundPedestal == null) return;
        if (validPedestal() == null) return;
        if (!hasConvertible(level)) return;

        double x1 = boundPedestal.getX() + 0.5;
        double y1 = boundPedestal.getY() + 0.6;
        double z1 = boundPedestal.getZ() + 0.5;
        double x2 = pos.getX() + 0.5;
        double y2 = pos.getY() + 0.4;
        double z2 = pos.getZ() + 0.5;
        int points = 4;
        for (int i = 0; i < points; i++) {
            double t = (i + level.random.nextDouble()) / points;
            level.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t,
                    1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (boundPedestal != null) {
            tag.putInt("BoundX", boundPedestal.getX());
            tag.putInt("BoundY", boundPedestal.getY());
            tag.putInt("BoundZ", boundPedestal.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("BoundX")) {
            boundPedestal = new BlockPos(tag.getInt("BoundX"), tag.getInt("BoundY"), tag.getInt("BoundZ"));
        } else {
            boundPedestal = null;
        }
    }

    // 把绑定信息同步到客户端，供手持权杖时画蓝色连接线
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }
}

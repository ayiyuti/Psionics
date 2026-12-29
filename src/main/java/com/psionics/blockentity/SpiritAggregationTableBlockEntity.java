package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.spirit.AggregationRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * 灵能聚合台：魔法线专属工作台，没有界面。
 *
 * - 手持任意物品右键：把 1 个物品放上台面作为核心材料（已有则交换）；
 * - 空手右键：取回台面上的物品（聚合完成后就是产物）；
 * - 手持灵能权杖右键：材料配齐时开始聚合；
 * - 输入红石信号：信号上升沿时开始聚合；
 * - 台面有核心材料时，扫描周围灵能台座顶面的展示物品，
 *   聚合过程粒子从台座流向聚合台，
 *   聚合完成消耗核心与台座材料，产物出现在台面上。
 */
public class SpiritAggregationTableBlockEntity extends BlockEntity {

    /** 聚合耗时（tick） */
    public static final int CRAFT_TIME = 100;
    /** 扫描台座的水平半径 / 垂直范围 */
    public static final int SCAN_RADIUS = 5;
    public static final int SCAN_HEIGHT = 3;

    /** 台面上的核心材料（聚合完成后变成产物） */
    private ItemStack core = ItemStack.EMPTY;
    /** 聚合进度，-1 为空闲 */
    private int progress = -1;
    /** 当前正在聚合的配方 */
    private AggregationRecipes.Recipe activeRecipe;
    /** 上一 tick 是否被红石充能（用于检测红石信号上升沿） */
    private boolean wasPowered;

    public SpiritAggregationTableBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_AGGREGATION_BE.get(), pos, state);
    }

    public ItemStack getCore() {
        return core;
    }

    public void setCore(ItemStack stack) {
        this.core = stack;
        this.progress = -1;
        this.activeRecipe = null;
        syncClient();
        setChanged();
    }

    public int getProgress() {
        return progress;
    }

    /** 聚合进度 0~1，渲染用 */
    public float getProgressFraction() {
        return progress < 0 ? 0 : Math.min(1F, progress / (float) CRAFT_TIME);
    }

    /** 扫描附近台座顶面的展示物品，统计每种物品的可用台座数 */
    private Map<net.minecraft.world.item.Item, Integer> scanPedestals() {
        Map<net.minecraft.world.item.Item, Integer> available = new HashMap<>();
        if (!(level instanceof ServerLevel serverLevel)) return available;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                worldPosition.offset(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            if (p.equals(worldPosition)) continue;
            if (level.getBlockEntity(p) instanceof SpiritPedestalBlockEntity pedestal) {
                ItemStack display = pedestal.getDisplay();
                if (!display.isEmpty()) {
                    available.merge(display.getItem(), 1, Integer::sum);
                }
            }
        }
        return available;
    }

    /** 收集参与当前配方的台座：同种材料需要几份就取几个台座（供消耗与粒子流定位） */
    private java.util.List<BlockPos> findIngredientPedestals(AggregationRecipes.Recipe recipe) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        if (!(level instanceof ServerLevel)) return out;
        // 每种材料需要的份数
        Map<net.minecraft.world.item.Item, Integer> need = new HashMap<>();
        for (net.minecraft.world.item.Item ing : recipe.ingredients()) need.merge(ing, 1, Integer::sum);
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                worldPosition.offset(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            if (p.equals(worldPosition)) continue;
            if (level.getBlockEntity(p) instanceof SpiritPedestalBlockEntity pedestal) {
                ItemStack display = pedestal.getDisplay();
                if (display.isEmpty()) continue;
                net.minecraft.world.item.Item item = display.getItem();
                Integer remaining = need.get(item);
                if (remaining != null && remaining > 0) {
                    out.add(p.immutable());
                    need.put(item, remaining - 1);
                }
            }
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritAggregationTableBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (be.core.isEmpty() || be.progress < 0) return;
        if (be.activeRecipe == null) return;

        be.progress++;
        be.setChanged();

        // 粒子：从每个材料台座向聚合台流动的光点
        if (be.progress % 5 == 0) {
            java.util.List<BlockPos> pedestals = be.findIngredientPedestals(be.activeRecipe);
            Vec3 target = Vec3.atCenterOf(pos).add(0, 0.6, 0);
            int phase = (be.progress / 5) % 10;
            for (BlockPos p : pedestals) {
                Vec3 from = Vec3.atCenterOf(p).add(0, 0.7, 0);
                double t = phase / 10.0;
                Vec3 point = from.add(target.subtract(from).scale(t));
                serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                        point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                    1, 0.25, 0.1, 0.25, 0.0);
        }

        if (be.progress >= CRAFT_TIME) {
            // 消耗台座材料：选中的每个台座各取走 1 个展示物品
            java.util.List<BlockPos> pedestals = be.findIngredientPedestals(be.activeRecipe);
            for (BlockPos p : pedestals) {
                if (level.getBlockEntity(p) instanceof SpiritPedestalBlockEntity pedestal) {
                    ItemStack display = pedestal.getDisplay();
                    if (display.isEmpty()) continue;
                    display.shrink(1);
                    pedestal.setDisplay(display.isEmpty() ? ItemStack.EMPTY : display);
                }
            }
            // 核心材料变成产物
            be.core = be.activeRecipe.result().copy();
            be.progress = -1;
            be.activeRecipe = null;
            be.syncClient();
            be.setChanged();
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.5F);
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                    12, 0.3, 0.2, 0.3, 0.02);
        }
    }

    /**
     * 尝试开始聚合（灵能权杖右键或红石信号触发）。
     * 返回给玩家的提示消息；红石触发时忽略返回值。
     */
    public Component tryStart() {
        if (progress >= 0) {
            return Component.literal("聚合进行中，请稍候");
        }
        if (core.isEmpty()) {
            return Component.literal("台面上还没有核心材料");
        }
        var recipes = AggregationRecipes.byCore(core.getItem());
        if (recipes.isEmpty()) {
            return Component.literal("聚合台不认识这个核心材料");
        }
        Map<net.minecraft.world.item.Item, Integer> available = scanPedestals();
        for (AggregationRecipes.Recipe r : recipes) {
            if (AggregationRecipes.match(core.getItem(), available) == r) {
                progress = 0;
                activeRecipe = r;
                setChanged();
                return Component.literal("材料配齐，开始聚合");
            }
        }
        return needsHint(recipes, available);
    }

    /** 红石信号变化：信号上升沿时尝试开始聚合 */
    public void checkRedstone(Level level, BlockPos pos) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered && !wasPowered) {
            tryStart();
        }
        wasPowered = powered;
        setChanged();
    }

    /** 放上核心材料时检查配方，给玩家提示启动方式或所需材料 */
    public Component checkRecipeHint() {
        var recipes = AggregationRecipes.byCore(core.getItem());
        if (recipes.isEmpty()) {
            return Component.literal("聚合台不认识这个核心材料");
        }
        Map<net.minecraft.world.item.Item, Integer> available = scanPedestals();
        for (AggregationRecipes.Recipe r : recipes) {
            if (AggregationRecipes.match(core.getItem(), available) == r) {
                return Component.literal("材料配齐，用灵能权杖右键聚合台或输入红石信号开始聚合");
            }
        }
        return needsHint(recipes, available);
    }

    /** 没配齐时：提示第一种配方的材料清单 */
    private Component needsHint(java.util.List<AggregationRecipes.Recipe> recipes,
                                Map<net.minecraft.world.item.Item, Integer> available) {
        AggregationRecipes.Recipe r = recipes.get(0);
        StringBuilder sb = new StringBuilder("台座上还需要：");
        Map<net.minecraft.world.item.Item, Integer> need = new HashMap<>();
        for (net.minecraft.world.item.Item ing : r.ingredients()) need.merge(ing, 1, Integer::sum);
        boolean first = true;
        for (var e : need.entrySet()) {
            if (!first) sb.append("、");
            int have = available.getOrDefault(e.getKey(), 0);
            sb.append(have).append("/").append(e.getValue()).append(" ")
              .append(new ItemStack(e.getKey()).getHoverName().getString());
            first = false;
        }
        return Component.literal(sb.toString());
    }

    private void syncClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put("Core", core.save(new CompoundTag()));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Core", core.save(new CompoundTag()));
        tag.putInt("Progress", progress);
        tag.putBoolean("WasPowered", wasPowered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        core = ItemStack.of(tag.getCompound("Core"));
        progress = tag.getInt("Progress");
        wasPowered = tag.getBoolean("WasPowered");
        if (progress >= 0 && core.isEmpty()) progress = -1;
        if (progress >= 0 && activeRecipe == null) {
            // 读档后重新匹配配方
            var available = scanPedestals();
            activeRecipe = AggregationRecipes.match(core.getItem(), available);
            if (activeRecipe == null) progress = -1;
        }
    }
}

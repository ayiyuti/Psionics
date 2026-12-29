package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵能书架：消耗灵能提供神化（Apotheosis）附魔台属性的功能方块。
 *
 * - 内置灵能缓冲，灵能球命中充能；
 * - 空手/权杖右键呼出预设轮盘直接选定（1.78.0 起），切换时扣一笔灵能，维持属性每秒再扣一笔；
 * - 灵能耗尽时属性回落到「均衡」档（免费档），恢复灵能后自动回到所选预设；
 * - 属性通过神化的 IEnchantingBlock 接口提供给相邻的（神化）附魔台，
 *   未安装神化时方块仍可放置和充能，只是不提供属性。
 */
public class SpiritBookshelfBlockEntity extends BlockEntity {

    /** 灵能缓冲上限 */
    public static final int CAPACITY = 10_000;

    /** 属性预设：名称 / 切换消耗 / 每秒维持 / 最大位阶 / 位阶 / 量子化 / 阿卡那 / 校准 / 线索数 */
    public record Preset(String name, int switchCost, int upkeep,
                         float maxEterna, float eterna, float quanta, float arcana, float rectification, int clues) {}

    public static final Preset[] PRESETS = {
            new Preset("均衡", 1000, 2, 15, 1.5F, 3, 2, 2, 0),
            new Preset("位阶专精", 2500, 5, 45, 2.5F, 0, 0, 0, 0),
            new Preset("量子专精", 2500, 5, 0, 0, 50, 0, 25, 0),
            new Preset("阿卡那专精", 2500, 5, 0, 0, 0, 25, 0, 1),
            new Preset("校准专精", 2500, 5, 0, 0, 10, 0, 40, 0),
            new Preset("巅峰", 4000, 8, 50, 3, 10, 8, 10, 1),
    };

    private int preset = 0;
    private int energy = 0;

    public SpiritBookshelfBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_BOOKSHELF_BE.get(), pos, state);
    }

    public int getPreset() {
        return preset;
    }

    public int getEnergy() {
        return energy;
    }

    public void setEnergy(int value) {
        this.energy = Math.max(0, Math.min(CAPACITY, value));
        syncClient();
        setChanged();
    }

    /** 当前生效的属性：灵能耗尽时回落到均衡档 */
    public Preset effectivePreset() {
        return energy > 0 ? PRESETS[preset] : PRESETS[0];
    }

    /** 轮换到下一个预设，返回 1=成功 0=灵能不足 -1=已是最后一个（循环，不会出现） */
    public int cyclePreset() {
        int next = (preset + 1) % PRESETS.length;
        int cost = PRESETS[next].switchCost();
        if (energy < cost) return 0;
        energy -= cost;
        preset = next;
        syncClient();
        setChanged();
        return 1;
    }

    /** 直接选定预设（轮盘用）：0=灵能不足 1=成功 2=与当前相同不扣费 -1=下标非法 */
    public int selectPreset(int index) {
        if (index < 0 || index >= PRESETS.length) return -1;
        if (index == preset) return 2;
        int cost = PRESETS[index].switchCost();
        if (energy < cost) return 0;
        energy -= cost;
        preset = index;
        syncClient();
        setChanged();
        return 1;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritBookshelfBlockEntity be) {
        // 每秒扣维持消耗；扣不动就停摆（属性回落到均衡档）
        if (level.getGameTime() % 20L == 0L && be.energy > 0) {
            Preset p = PRESETS[be.preset];
            be.energy = Math.max(0, be.energy - p.upkeep());
            be.syncClient();
            be.setChanged();
        }
    }

    private void syncClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putInt("Preset", preset);
        tag.putInt("Energy", energy);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Preset", preset);
        tag.putInt("Energy", energy);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        preset = Math.floorMod(tag.getInt("Preset"), PRESETS.length);
        energy = Math.max(0, Math.min(CAPACITY, tag.getInt("Energy")));
    }
}

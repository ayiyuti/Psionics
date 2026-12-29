package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵能信标：放入精魄当燃料，给周围 16 格内的玩家持续提供
 * 生命恢复 I + 急迫 I。普通精魄烧 5 分钟，灵灾精魄烧 15 分钟。
 * 手持精魄右键补充燃料，空手右键查看剩余时间。
 */
public class SpiritBeaconBlockEntity extends BlockEntity {

    /** 增益作用半径 */
    public static final int RANGE = 16;
    /** 燃料上限（tick） */
    public static final int MAX_FUEL = 60000;
    /** 一张普通精魄烧多久（5 分钟 = 6000 tick） */
    public static final int FUEL_PER_ESSENCE = 6000;
    /** 一张灵灾精魄烧多久（15 分钟 = 18000 tick） */
    public static final int FUEL_PER_CALAMITY = 18000;
    /** 每隔多少 tick 刷新一次增益 */
    private static final int EFFECT_INTERVAL = 40;

    /** 剩余燃料（tick） */
    private int fuel = 0;

    public SpiritBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_BEACON_BE.get(), pos, state);
    }

    public int getFuel() {
        return fuel;
    }

    /** 手持精魄补充燃料：普通精魄 5 分钟，灵灾精魄 15 分钟。返回是否成功 */
    public boolean addFuel(ItemStack stack) {
        int add;
        if (stack.getItem() == GoldWorks.CALAMITY_ESSENCE.get()) {
            add = FUEL_PER_CALAMITY;
        } else if (stack.getItem() == GoldWorks.SPIRIT_ESSENCE.get()) {
            add = FUEL_PER_ESSENCE;
        } else {
            return false;
        }
        if (fuel >= MAX_FUEL) return false;
        fuel = Math.min(MAX_FUEL, fuel + add);
        setChanged();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  SpiritBeaconBlockEntity beacon) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (beacon.fuel <= 0) return;
        beacon.fuel--;
        if (beacon.fuel == 0) beacon.setChanged();

        // 每隔一段时间给范围内的玩家刷新增益
        if (serverLevel.getGameTime() % EFFECT_INTERVAL != 0) return;
        boolean any = false;
        for (ServerPlayer p : serverLevel.players()) {
            if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                    > (double) RANGE * RANGE) continue;
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 100, 0, true, false));
            any = true;
        }
        if (any) {
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    3, 0.3, 0.5, 0.3, 0.01);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuel = tag.getInt("Fuel");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Fuel", fuel);
    }
}

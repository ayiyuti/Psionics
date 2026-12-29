package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.item.SpiritEssenceItem;
import com.psionics.spirit.SpiritCalamity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 精魄复制阵：放入一张精魄当模板，用灵能球术式弹命中充能，
 * 攒满 800 灵能就复制出一张相同的精魄（模板保留，可继续复制）。
 * 灵灾期间灵能躁动，同样的术式弹充能翻倍。
 */
public class EssenceCopierBlockEntity extends BlockEntity {

    /** 复制一张精魄需要的灵能 */
    public static final int CAPACITY = 800;
    /** 每发灵能球术式弹充入的灵能 */
    public static final int CHARGE_PER_HIT = 100;

    /** 精魄模板（可为空） */
    private ItemStack template = ItemStack.EMPTY;
    /** 当前充能进度 */
    private int charge = 0;

    public EssenceCopierBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.ESSENCE_COPIER_BE.get(), pos, state);
    }

    public ItemStack getTemplate() {
        return template;
    }

    public int getCharge() {
        return charge;
    }

    /** 是否已放入模板、可以充能（任何精魄都能当模板，没记生物信息的复制出普通精魄） */
    public boolean hasTemplate() {
        return !template.isEmpty();
    }

    /** 物品能否当复制模板：本模组精魄照旧，装了灵灾（Malum）时其精魄也认 */
    public static boolean isValidTemplate(ItemStack stack) {
        return stack.getItem() instanceof com.psionics.item.SpiritEssenceItem
                || com.psionics.compat.MalumSpiritCompat.isSpirit(stack);
    }

    /** 放入精魄模板（调用前确认空槽），返回是否成功 */
    public boolean setTemplate(ItemStack stack) {
        if (!template.isEmpty()) return false;
        if (!isValidTemplate(stack)) return false;
        template = stack.copy();
        template.setCount(1);
        setChanged();
        return true;
    }

    /** 取回模板 */
    public ItemStack takeTemplate() {
        ItemStack out = template;
        template = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    /**
     * 灵能球术式弹命中：充入灵能，攒满复制一张精魄。
     * 返回实际吸收的灵能（0 = 没吃进灵能：没模板或已满）。
     */
    public int receiveSpirit(ServerLevel level, int amount) {
        if (!hasTemplate() || amount <= 0) return 0;
        int before = charge;
        charge = Math.min(CAPACITY, charge + amount);
        int used = charge - before;
        if (used <= 0) return 0;

        if (charge >= CAPACITY) {
            // 复制完成：弹出一张相同精魄，进度清零，模板保留
            charge = 0;
            ItemStack copy = template.copy();
            var drop = new net.minecraft.world.entity.item.ItemEntity(level,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5,
                    copy);
            level.addFreshEntity(drop);
            level.sendParticles(ParticleTypes.END_ROD,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    16, 0.3, 0.4, 0.3, 0.05);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    6, 0.2, 0.3, 0.2, 0.0);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS, 1.0F, 0.6F);
        } else {
            level.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    5, 0.2, 0.3, 0.2, 0.02);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_HIT,
                    SoundSource.BLOCKS, 0.7F, 1.4F);
        }
        setChanged();
        return used;
    }

    /** 灵灾期间充能翻倍 */
    public int chargePerHit(ServerLevel level) {
        return SpiritCalamity.isActive(level, worldPosition)
                ? CHARGE_PER_HIT * 2 : CHARGE_PER_HIT;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        template = ItemStack.of(tag.getCompound("Template"));
        charge = tag.getInt("Charge");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!template.isEmpty()) tag.put("Template", template.save(new CompoundTag()));
        tag.putInt("Charge", charge);
    }
}

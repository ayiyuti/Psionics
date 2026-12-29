package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.item.GunPluginItem;
import com.psionics.item.SpellRoundItem;
import com.psionics.item.SpiritColorizerItem;
import com.psionics.item.SpiritGunItem;
import com.psionics.menu.WeaponConfigTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/**
 * 武器配置台方块实体。
 *
 * 槽位：0=枪，1=染色罐，2..19=弹匣（18 格），20=弹匣插件，21=核心插件。
 *
 * 逻辑（全部在 setChanged 里触发，无需 tick）：
 * - 枪放入：把枪 NBT 里的弹匣装进弹匣格；
 * - 弹匣格变化：实时同步回枪 NBT（取走枪时配置自然跟随）；
 * - 染色罐放入：消耗一个，给枪换色；
 * - 插件放入：与枪当前档位不同则换装（旧插件退回槽位，可降级/互换），插件不消耗。
 */
public class WeaponConfigTableBlockEntity extends BlockEntity implements MenuProvider {

    /** 机器格总数：枪 1 + 染色 1 + 弹匣 18 + 插件 2 */
    public static final int SLOTS = 22;
    public static final int GUN_SLOT = 0;
    public static final int COLOR_SLOT = 1;
    public static final int MAG_FIRST = 2;
    public static final int MAG_LAST = 19;   // 含
    public static final int MAG_PLUGIN_SLOT = 20;
    public static final int CORE_PLUGIN_SLOT = 21;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return WeaponConfigTableBlockEntity.this.isItemValid(slot, stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** 上一帧枪槽是否有枪（检测放入/取出） */
    private boolean hadGun = false;
    /** 防 setChanged 递归 */
    private boolean processing = false;

    public WeaponConfigTableBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.WEAPON_CONFIG_BE.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** 槽位准入判定（Menu 的 mayPlace 复用同一逻辑） */
    public boolean isItemValid(int slot, ItemStack stack) {
        ItemStack weapon = items.getStackInSlot(GUN_SLOT);
        boolean hasGun = !weapon.isEmpty();
        boolean isWand = weapon.getItem() instanceof com.psionics.item.SpiritWandItem;
        return switch (slot) {
            case GUN_SLOT -> stack.getItem() instanceof com.psionics.item.SpiritGunItem
                    || stack.getItem() instanceof com.psionics.item.SpiritWandItem;
            case COLOR_SLOT -> hasGun && !isWand && stack.getItem() instanceof SpiritColorizerItem;
            case MAG_PLUGIN_SLOT -> hasGun && !isWand
                    && stack.getItem() instanceof GunPluginItem p
                    && "mag".equals(p.getPluginType())
                    && !p.getTier().equals(SpiritGunItem.getMagPlugin(weapon));
            case CORE_PLUGIN_SLOT -> hasGun && !isWand
                    && stack.getItem() instanceof GunPluginItem p
                    && "core".equals(p.getPluginType())
                    && !p.getTier().equals(SpiritGunItem.getCorePlugin(weapon));
            default -> {
                if (slot < MAG_FIRST || slot > MAG_LAST) yield false;
                yield hasGun
                        && stack.getItem() instanceof SpellRoundItem
                        && !SpellRoundItem.getSpell(stack).isEmpty()
                        && slot - MAG_FIRST < usableMagSlots();
            }
        };
    }

    /** 枪/权杖当前可用的弹匣格数（界面置灰锁定格用） */
    public int usableMagSlots() {
        ItemStack weapon = items.getStackInSlot(GUN_SLOT);
        if (weapon.isEmpty()) return 0;
        if (weapon.getItem() instanceof com.psionics.item.SpiritWandItem) return 1;
        return SpiritGunItem.magSize(weapon);
    }

    private void processChanges() {
        if (processing) return;
        processing = true;
        try {
            ItemStack weapon = items.getStackInSlot(GUN_SLOT);
            boolean hasWeapon = !weapon.isEmpty();
            boolean isWand = weapon.getItem() instanceof com.psionics.item.SpiritWandItem;

            if (hasWeapon && !hadGun) {
                // 刚放入枪/权杖：把 NBT 里的弹装进格子（先清空弹匣格，防止残留与 NBT 叠加刷物品）
                clearMagSlots();
                if (isWand) {
                    ItemStack round = com.psionics.item.SpiritWandItem.getRound(weapon);
                    if (!round.isEmpty()) items.setStackInSlot(MAG_FIRST, round);
                } else {
                    loadMagazineToSlots(weapon);
                }
            }
            if (!hasWeapon && hadGun) {
                // 枪/权杖被取走：弹跟着走（NBT 已实时同步），清空格子防止地上多出一份
                clearMagSlots();
            }
            hadGun = hasWeapon;

            if (hasWeapon) {
                if (isWand) {
                    // 弹匣格 → 权杖 NBT（实时同步，只有第一格有效）
                    ItemStack first = items.getStackInSlot(MAG_FIRST);
                    if (first.isEmpty()) {
                        com.psionics.item.SpiritWandItem.clearRound(weapon);
                    } else {
                        com.psionics.item.SpiritWandItem.setRound(weapon, first);
                    }
                } else {
                    // 弹匣格 → 枪 NBT（实时同步）
                    saveMagazineToGun(weapon);

                    // 染色罐：消耗一个并换色
                    ItemStack jar = items.getStackInSlot(COLOR_SLOT);
                    if (!jar.isEmpty() && jar.getItem() instanceof SpiritColorizerItem colorizer) {
                        if (!colorizer.getColorId().equals(SpiritGunItem.getColorId(weapon))) {
                            SpiritGunItem.setColor(weapon, colorizer.getColorId());
                            jar.shrink(1);
                        }
                    }

                    // 弹匣插件：与当前档位不同则换装，旧插件退回槽位（可降级/互换，不消耗）
                    ItemStack magPlug = items.getStackInSlot(MAG_PLUGIN_SLOT);
                    if (!magPlug.isEmpty() && magPlug.getItem() instanceof GunPluginItem mp
                            && "mag".equals(mp.getPluginType())) {
                        String cur = SpiritGunItem.getMagPlugin(weapon);
                        if (!mp.getTier().equals(cur)) {
                            SpiritGunItem.setMagPlugin(weapon, mp.getTier());
                            items.setStackInSlot(MAG_PLUGIN_SLOT,
                                    cur.isEmpty() ? ItemStack.EMPTY : GunPluginItem.stackOf("mag", cur));
                        }
                    }

                    // 核心插件：与当前档位不同则换装，旧插件退回槽位（可降级/互换，不消耗）
                    ItemStack corePlug = items.getStackInSlot(CORE_PLUGIN_SLOT);
                    if (!corePlug.isEmpty() && corePlug.getItem() instanceof GunPluginItem cp
                            && "core".equals(cp.getPluginType())) {
                        String cur = SpiritGunItem.getCorePlugin(weapon);
                        if (!cp.getTier().equals(cur)) {
                            SpiritGunItem.setCorePlugin(weapon, cp.getTier());
                            items.setStackInSlot(CORE_PLUGIN_SLOT,
                                    cur.isEmpty() ? ItemStack.EMPTY : GunPluginItem.stackOf("core", cur));
                        }
                    }
                }
            }
        } finally {
            processing = false;
        }
    }

    private void clearMagSlots() {
        for (int slot = MAG_FIRST; slot <= MAG_LAST; slot++) {
            items.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    private void loadMagazineToSlots(ItemStack gun) {
        var list = SpiritGunItem.getMagazine(gun);
        int slot = MAG_FIRST;
        for (int i = 0; i < list.size() && slot <= MAG_LAST; i++) {
            ItemStack round = ItemStack.of(list.getCompound(i));
            if (!round.isEmpty()) {
                items.setStackInSlot(slot, round);
                slot++;
            }
        }
    }

    private void saveMagazineToGun(ItemStack gun) {
        var list = new net.minecraft.nbt.ListTag();
        for (int slot = MAG_FIRST; slot <= MAG_LAST; slot++) {
            ItemStack s = items.getStackInSlot(slot);
            if (!s.isEmpty()) {
                CompoundTag t = new CompoundTag();
                s.save(t);
                list.add(t);
            }
        }
        gun.getOrCreateTag().put("Magazine", list);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide) {
            processChanges();
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        // 拆方块时弹匣格会以实物掉落，枪 NBT 里的弹匣副本要去掉，防止掉落两份
        ItemStack gun = items.getStackInSlot(GUN_SLOT);
        if (!gun.isEmpty()) {
            if (gun.getItem() instanceof com.psionics.item.SpiritWandItem) {
                com.psionics.item.SpiritWandItem.clearRound(gun);
            } else {
                gun.getOrCreateTag().remove("Magazine");
            }
        }
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new WeaponConfigTableMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        hadGun = !items.getStackInSlot(GUN_SLOT).isEmpty();
    }
}

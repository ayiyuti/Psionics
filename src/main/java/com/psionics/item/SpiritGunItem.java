package com.psionics.item;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritBulletEntity;
import com.psionics.spell.SpellGraph;
import com.psionics.spirit.BloodCurseHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 灵能枪：装填术式核心、消耗枪内灵能发射术式的单发武器。
 *
 * - 右键：开火（发射当前术式，消耗灵能，0.5 秒冷却）；
 * - 手持术式核心右键：装载该术式（核心不消耗，可随时切换）；
 * - 潜行 + 右键：从背包抽一块充能灵能石板，把石板灵能充进枪。
 *
 * 枪内灵能存在 NBT（Energy），术式存在 NBT（Spell）。
 */
public class SpiritGunItem extends Item {

    /** 插件档位：""=无插件，basic=初级，medium=中级，advanced=高级 */
    public static final String TIER_NONE = "";
    public static final String TIER_BASIC = "basic";
    public static final String TIER_MEDIUM = "medium";
    public static final String TIER_ADVANCED = "advanced";
    /** 各档位弹匣容量：无 4 / 初级 8 / 中级 12 / 高级 18 */
    public static final int BASE_MAG_SIZE = 4;
    /** 各档位灵能上限：无 1000 / 初级 1500 / 中级 2000 / 高级 3000 */
    public static final int BASE_CAPACITY = 1000;

    /** 光束射程（格） */
    public static final int BEAM_RANGE = 32;

    public SpiritGunItem(Properties props) {
        super(props);
    }

    /** 是否无限灵能（创造版术士发射器覆盖为 true：开火不检查也不扣灵能） */
    public boolean hasInfiniteEnergy(ItemStack gun) {
        return false;
    }

    public static int getEnergy(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? 0 : tag.getInt("Energy");
    }

    public static void setEnergy(ItemStack gun, int value) {
        gun.getOrCreateTag().putInt("Energy", Math.max(0, Math.min(maxEnergy(gun), value)));
    }

    // ===== 弹匣与升级（NBT）=====

    /** 弹匣：ListTag，元素为术式弹的 ItemStack NBT（只存非空弹，顺序即发射顺序） */
    public static net.minecraft.nbt.ListTag getMagazine(ItemStack gun) {
        return gun.getOrCreateTag().getList("Magazine", net.minecraft.nbt.Tag.TAG_COMPOUND);
    }

    // ===== 插件（NBT）=====

    /** 读取弹匣插件档位；旧存档没有插件 NBT 时，从旧升级数推导一次 */
    public static String getMagPlugin(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        if (tag != null && tag.contains("MagPlugin")) return tag.getString("MagPlugin");
        // 创造术士发射器：默认满配（弹匣 18 格）
        if (gun.getItem() instanceof CreativeSpiritGunItem) return TIER_ADVANCED;
        // 旧版升级数兼容：6+ → 高级，3-5 → 中级，1-2 → 初级
        int n = tag == null ? 0 : tag.getInt("MagUpgrades");
        return n >= 6 ? TIER_ADVANCED : n >= 3 ? TIER_MEDIUM : n >= 1 ? TIER_BASIC : TIER_NONE;
    }

    public static void setMagPlugin(ItemStack gun, String tier) {
        gun.getOrCreateTag().putString("MagPlugin", tier == null ? TIER_NONE : tier);
    }

    /** 读取核心插件档位；旧存档没有插件 NBT 时，从旧升级数推导一次 */
    public static String getCorePlugin(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        if (tag != null && tag.contains("CorePlugin")) return tag.getString("CorePlugin");
        // 创造术士发射器：默认满配
        if (gun.getItem() instanceof CreativeSpiritGunItem) return TIER_ADVANCED;
        // 旧版升级数兼容：3 → 高级，2 → 中级，1 → 初级
        int n = tag == null ? 0 : tag.getInt("CoreUpgrades");
        return n >= 3 ? TIER_ADVANCED : n == 2 ? TIER_MEDIUM : n == 1 ? TIER_BASIC : TIER_NONE;
    }

    public static void setCorePlugin(ItemStack gun, String tier) {
        gun.getOrCreateTag().putString("CorePlugin", tier == null ? TIER_NONE : tier);
    }

    // ===== 精魄弹匣：装上后接下来 N 发术式弹伤害翻倍 =====

    /** 精魄弹匣一次装填提供的强化发数 */
    public static final int ESSENCE_BOOST_SHOTS = 8;
    /** 精魄弹匣强化期间的伤害倍率 */
    public static final float ESSENCE_BOOST_MUL = 2.0F;

    /** 剩余强化发数（0 = 没装精魄弹匣或已用完） */
    public static int getEssenceBoost(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? 0 : tag.getInt("EssenceBoost");
    }

    public static void setEssenceBoost(ItemStack gun, int shots) {
        gun.getOrCreateTag().putInt("EssenceBoost", Math.max(0, shots));
    }

    /**
     * 开火前消耗一发强化：有强化时返回伤害倍率并扣减发数，
     * 没强化返回 1.0F。
     */
    public static float consumeEssenceBoost(ItemStack weapon) {
        int boost = getEssenceBoost(weapon);
        if (boost > 0) {
            setEssenceBoost(weapon, boost - 1);
            return ESSENCE_BOOST_MUL;
        }
        return 1.0F;
    }

    /** 档位中文名（tooltip / 界面用） */
    public static String pluginTierName(String tier) {
        return switch (tier) {
            case TIER_BASIC -> "初级";
            case TIER_MEDIUM -> "中级";
            case TIER_ADVANCED -> "高级";
            default -> "无";
        };
    }

    /** 当前弹匣容量：无插件 4 / 初级 8 / 中级 12 / 高级 18 */
    public static int magSize(ItemStack gun) {
        return switch (getMagPlugin(gun)) {
            case TIER_BASIC -> 8;
            case TIER_MEDIUM -> 12;
            case TIER_ADVANCED -> 18;
            default -> BASE_MAG_SIZE;
        };
    }

    /** 当前灵能上限：无插件 1000 / 初级 1500 / 中级 2000 / 高级 3000 */
    public static int maxEnergy(ItemStack gun) {
        return switch (getCorePlugin(gun)) {
            case TIER_BASIC -> 1500;
            case TIER_MEDIUM -> 2000;
            case TIER_ADVANCED -> 3000;
            default -> BASE_CAPACITY;
        };
    }

    /** 弹匣里的术式弹数量 */
    public static int countRounds(ItemStack gun) {
        int n = 0;
        var list = getMagazine(gun);
        for (int i = 0; i < list.size(); i++) {
            if (!ItemStack.of(list.getCompound(i)).isEmpty()) n++;
        }
        return n;
    }

    /** 看一眼弹匣里的第一发弹（不移除），空弹匣返回 EMPTY */
    public static ItemStack peekRound(ItemStack gun) {
        var list = getMagazine(gun);
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = ItemStack.of(list.getCompound(i));
            if (!s.isEmpty()) return s;
        }
        return ItemStack.EMPTY;
    }

    /** 消耗弹匣里的第一发弹（已弃用：弹匣里的弹永久保留，仅配置台可取出） */
    public static void consumeRound(ItemStack gun) {
        var list = getMagazine(gun);
        for (int i = 0; i < list.size(); i++) {
            ItemStack s = ItemStack.of(list.getCompound(i));
            if (!s.isEmpty()) {
                list.remove(i);
                return;
            }
        }
    }

    // ===== 当前选中弹（轮盘切换）=====

    /** 当前选中的弹索引（NBT "Selected"，默认 0） */
    public static int getSelected(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? 0 : tag.getInt("Selected");
    }

    public static void setSelected(ItemStack gun, int index) {
        gun.getOrCreateTag().putInt("Selected", Math.max(0, index));
    }

    /** 弹匣里第 index 发弹（越界返回 EMPTY；弹匣列表紧凑无空洞） */
    public static ItemStack roundAt(ItemStack gun, int index) {
        var list = getMagazine(gun);
        if (index < 0 || index >= list.size()) return ItemStack.EMPTY;
        return ItemStack.of(list.getCompound(index));
    }

    /** 往弹匣里加一发弹（不超容量返回 true） */
    public static boolean addRound(ItemStack gun, ItemStack round) {
        if (countRounds(gun) >= magSize(gun)) return false;
        CompoundTag t = new CompoundTag();
        round.save(t);
        getMagazine(gun).add(t);
        return true;
    }

    /** 老存档兼容：读取原始 Spell NBT（空串表示从未装载过术式） */
    public static String getRawSpell(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? "" : tag.getString("Spell");
    }

    public static String getSpell(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        String s = tag == null ? "" : tag.getString("Spell");
        return s.isEmpty() ? "bolt" : s;
    }

    public static void setSpell(ItemStack gun, String spell) {
        gun.getOrCreateTag().putString("Spell", spell);
    }

    /** 默认能量条颜色（未染色时的青色） */
    public static final int DEFAULT_COLOR = 0x40E0FF;

    /** 读取枪的染色 id，空串表示未染色（默认青） */
    public static String getColorId(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag == null ? "" : tag.getString("Color");
    }

    /** 血灵浸染：被血灵石板充过能的枪，特效强制血红，染色剂无法修改 */
    public static boolean isBloodTint(ItemStack gun) {
        CompoundTag tag = gun.getTag();
        return tag != null && tag.getBoolean("BloodTint");
    }

    /** 读取枪的能量条/弹体颜色（int RGB） */
    public static int getColorRgb(ItemStack gun) {
        if (isBloodTint(gun)) return 0xFF2020;
        String id = getColorId(gun);
        if (id.isEmpty()) return DEFAULT_COLOR;
        return switch (id) {
            case "red" -> 0xFF5040;
            case "azure" -> 0x4070FF;
            case "emerald" -> 0x35E88C;
            case "gold" -> 0xFFC845;
            default -> DEFAULT_COLOR;
        };
    }

    public static void setColor(ItemStack gun, String colorId) {
        gun.getOrCreateTag().putString("Color", colorId);
    }

    /** 染色显示名（未染色返回「默认青」） */
    public static String getColorName(ItemStack gun) {
        return switch (getColorId(gun)) {
            case "red" -> "炽焰红";
            case "azure" -> "幽蓝";
            case "emerald" -> "翡翠绿";
            case "gold" -> "辉金";
            default -> "默认青";
        };
    }

    private static SpellCoreItem coreFor(String spell) {
        return switch (spell) {
            case "burn" -> (SpellCoreItem) GoldWorks.SPELL_CORE_BURN.get();
            case "heal" -> (SpellCoreItem) GoldWorks.SPELL_CORE_HEAL.get();
            case "blink" -> (SpellCoreItem) GoldWorks.SPELL_CORE_BLINK.get();
            default -> (SpellCoreItem) GoldWorks.SPELL_CORE_BOLT.get();
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        // 手持灵能染色器：换色（不消耗，与装核心一致）
        if (other.getItem() instanceof SpiritColorizerItem colorizer) {
            if (!level.isClientSide) {
                // 血灵浸染的枪：特效强制血红，染色剂改不动
                if (isBloodTint(gun)) {
                    player.displayClientMessage(Component.translatable("msg.goldworks.blood_tint_locked"), true);
                } else {
                    setColor(gun, colorizer.getColorId());
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
                    player.displayClientMessage(Component.literal(
                            "已换色：" + colorizer.getDisplayName()), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
        }

        // 手持术式核心：装载术式（核心不消耗）
        if (other.getItem() instanceof SpellCoreItem core) {
            if (!level.isClientSide) {
                setSpell(gun, core.getSpell());
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
                player.displayClientMessage(Component.literal(
                        "已装载术式：" + other.getHoverName().getString()), true);
            }
            return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
        }

        // 手持精魄弹匣：装填强化（接下来 8 发术式弹伤害翻倍，弹匣消耗）
        if (other.getItem() instanceof EssenceMagazineItem) {
            if (!level.isClientSide) {
                setEssenceBoost(gun, ESSENCE_BOOST_SHOTS);
                other.shrink(1);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.2F);
                player.displayClientMessage(Component.literal(
                        "已装填精魄弹匣：接下来 " + ESSENCE_BOOST_SHOTS + " 发术式弹伤害翻倍"), true);
            }
            return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
        }

        // 潜行 + 右键：从背包抽充能石板充能
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int before = getEnergy(gun);
                int drawn = drawEnergyFromSlates(player, maxEnergy(gun) - before, gun);
                if (drawn > 0) {
                    setEnergy(gun, before + drawn);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.9F);
                    player.displayClientMessage(Component.literal(
                            (isBloodTint(gun) ? "充入血灵能 +" : "充入灵能 +") + drawn
                                    + "（" + getEnergy(gun) + "/" + maxEnergy(gun) + "）"), true);
                } else {
                    player.displayClientMessage(Component.literal(
                            "背包里没有充能的灵能石板"), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
        }

        // 开火：光束——瞬时射线检测，指哪打哪，弹道画成一条光束
        if (!level.isClientSide) {
            // 1. 确定术式：优先用轮盘选中的弹（弹不消耗，只耗能量）；
            //    弹匣为空时退回 Spell NBT（老存档兜底）
            ItemStack round = roundAt(gun, getSelected(gun));
            if (round.isEmpty()) round = peekRound(gun);
            return fireRound(level, player, gun, round, this);
        }
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    /**
     * 用 weapon 发射 round：带 SpellGraph 走图引擎，老式 Spell 走光束；
     * 能量从 weapon 的 NBT 扣，冷却挂在 cooldownItem 上（枪与权杖共用）。
     */
    public static InteractionResultHolder<ItemStack> fireRound(Level level, Player player, ItemStack weapon, ItemStack round, Item cooldownItem) {
        // 灵能环境：灵能含量过低时魔法类装置无法使用
        if (level instanceof ServerLevel serverLevel
                && !com.psionics.spirit.SpiritEnvironmentEffects.magicUsable(
                        serverLevel, player.blockPosition())) {
            player.displayClientMessage(Component.literal("环境灵能过低，术式无法凝聚"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }

        // PSI 风格自定义术式：弹带 SpellGraph 时走新引擎
        SpellGraph graph = SpellGraph.fromRound(round);
        if (graph != null) {
            return fireGraph(level, player, weapon, graph, cooldownItem);
        }

        String spell;
        if (!round.isEmpty()) {
            spell = SpellRoundItem.getSpell(round);
            if (spell.isEmpty()) spell = getSpell(weapon);
        } else if (!getRawSpell(weapon).isEmpty()) {
            spell = getSpell(weapon);
        } else {
            player.displayClientMessage(Component.literal("弹匣空了，去武器配置台装填术式弹"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }

        // 2. 能量检查（弹永久保留，开火只消耗灵能）；灵压越高魔法设备效率越强，能耗最低打五折
        float efficiency = level instanceof ServerLevel serverLevel
                ? com.psionics.spirit.SpiritEnvironmentEffects.deviceEfficiency(serverLevel, player)
                : 1.0F;
        int cost = Math.round(coreFor(spell).energyCost() * efficiency);
        int energy = getEnergy(weapon);
        boolean infinite = weapon.getItem() instanceof SpiritGunItem g && g.hasInfiniteEnergy(weapon);
        if (!infinite && energy < cost) {
            player.displayClientMessage(Component.literal("灵能不足，潜行右键用充能石板补充"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }
        if (!infinite) setEnergy(weapon, energy - cost);

        // 血灵浸染的枪开火：使用血灵能，射手沾染血的诅咒
        if (isBloodTint(weapon)) {
            BloodCurseHandler.applyTo(player);
        }

        Vec3 start = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        Vec3 end = start.add(dir.scale(BEAM_RANGE));

        // 先做方块射线，再在射线路径上找实体（取更近的命中）
        BlockHitResult blockHit = level.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 blockPoint = blockHit.getLocation();
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, player, start, blockPoint,
                new AABB(start, blockPoint).inflate(0.5),
                e -> e != player && !e.isSpectator() && e.isPickable());

        Vec3 hitPoint;
        Entity target = null;
        if (entityHit != null) {
            target = entityHit.getEntity();
            hitPoint = entityHit.getLocation();
        } else {
            hitPoint = blockPoint;
        }

        if (level instanceof ServerLevel serverLevel) {
            // 光束：从枪口（眼前约 1.2 格）画到命中点，颜色跟枪的染色走
            SpiritBulletEntity.spawnBeam(serverLevel, start.add(dir.scale(1.2)), hitPoint, getColorRgb(weapon));
            // 精魄弹匣强化：有强化时消耗一发，术式伤害翻倍
            SpiritBulletEntity.applySpell(serverLevel, spell, hitPoint, target, player,
                    1.0F, consumeEssenceBoost(weapon));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.4F);
        player.getCooldowns().addCooldown(cooldownItem, 10);
        return InteractionResultHolder.sidedSuccess(weapon, level.isClientSide);
    }

    /** PSI 风格自定义术式开火：按执行链逐效果施加，修饰符改变弹道、范围与数值。 */
    public static InteractionResultHolder<ItemStack> fireGraph(Level level, Player player, ItemStack weapon, SpellGraph raw, Item cooldownItem) {
        // 灵能环境：灵能含量过低时魔法类装置无法使用
        if (level instanceof ServerLevel serverLevel
                && !com.psionics.spirit.SpiritEnvironmentEffects.magicUsable(
                        serverLevel, player.blockPosition())) {
            player.displayClientMessage(Component.literal("环境灵能过低，术式无法凝聚"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }

        SpellGraph graph = copyGraph(raw);
        graph.attachModifiers();
        String err = graph.validate();
        if (err != null) {
            player.displayClientMessage(Component.literal("术式无效：" + err), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }

        // 能量检查（弹永久保留，开火只消耗灵能）；灵压越高魔法设备效率越强，能耗最低打五折
        float graphEfficiency = level instanceof ServerLevel serverLevel
                ? com.psionics.spirit.SpiritEnvironmentEffects.deviceEfficiency(serverLevel, player)
                : 1.0F;
        int cost = Math.round(graph.totalCost() * graphEfficiency);
        int energy = getEnergy(weapon);
        boolean infinite = weapon.getItem() instanceof SpiritGunItem g && g.hasInfiniteEnergy(weapon);
        if (!infinite && energy < cost) {
            player.displayClientMessage(Component.literal("灵能不足（需要 " + cost + "），潜行右键用充能石板补充"), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
            return InteractionResultHolder.fail(weapon);
        }
        if (!infinite) setEnergy(weapon, energy - cost);

        // 血灵浸染的枪开火：使用血灵能，射手沾染血的诅咒
        if (isBloodTint(weapon)) {
            BloodCurseHandler.applyTo(player);
        }

        // 修饰符：分裂=3 条射线（±5°），穿透=每条射线最多 3 个目标，范围=命中点 2.5 格 AOE
        boolean multishot = graphHasMod(graph, "multishot");
        boolean pierce = graphHasMod(graph, "pierce");
        boolean radius = graphHasMod(graph, "radius");

        Vec3 start = player.getEyePosition();
        Vec3 baseDir = player.getLookAngle();
        Vec3[] dirs = multishot
                ? new Vec3[]{yawOffset(baseDir, -5), baseDir, yawOffset(baseDir, 5)}
                : new Vec3[]{baseDir};

        List<Entity> targets = new ArrayList<>();
        Vec3 primaryHit = start.add(baseDir.scale(BEAM_RANGE));

        if (level instanceof ServerLevel serverLevel) {
            for (Vec3 dir : dirs) {
                Vec3 end = start.add(dir.scale(BEAM_RANGE));
                BlockHitResult blockHit = level.clip(new ClipContext(start, end,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 blockPoint = blockHit.getLocation();
                EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, player, start, blockPoint,
                        new AABB(start, blockPoint).inflate(0.5),
                        e -> e != player && !e.isSpectator() && e.isPickable());
                Vec3 hitPoint = entityHit != null ? entityHit.getLocation() : blockPoint;

                SpiritBulletEntity.spawnBeam(serverLevel, start.add(dir.scale(1.2)), hitPoint, getColorRgb(weapon));

                if (entityHit != null) {
                    if (pierce) {
                        List<Entity> along = serverLevel.getEntities(player, new AABB(start, blockPoint).inflate(0.5),
                                e -> e != player && !e.isSpectator() && e.isPickable() && e instanceof net.minecraft.world.entity.LivingEntity);
                        along.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(start)));
                        for (int i = 0; i < Math.min(3, along.size()); i++)
                            if (!targets.contains(along.get(i))) targets.add(along.get(i));
                    } else if (!targets.contains(entityHit.getEntity())) {
                        targets.add(entityHit.getEntity());
                    }
                }
                if (radius) {
                    for (Entity e : serverLevel.getEntities(player, new AABB(hitPoint, hitPoint).inflate(2.5),
                            e -> e != player && !e.isSpectator() && e.isAlive() && e instanceof net.minecraft.world.entity.LivingEntity))
                        if (!targets.contains(e)) targets.add(e);
                }
                if (!multishot) primaryHit = hitPoint;
            }

            // 精魄弹匣强化：有强化时消耗一发，术式伤害翻倍
            SpiritBulletEntity.applyGraph(serverLevel, graph, primaryHit, targets, player,
                    1.0F, consumeEssenceBoost(weapon));
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.4F);
        // 修饰符越多冷却越长；每个「迅捷」缩短 4 tick（最低 5）
        int mods = 0, swift = 0;
        for (SpellGraph.Piece p : graph.pieces) {
            if (SpellGraph.isModifier(p.id)) {
                mods++;
                if (p.id.equals("swiftness")) swift++;
            }
        }
        int cooldown = Math.max(5, (mods > 0 ? 20 : 10) - 4 * swift);
        player.getCooldowns().addCooldown(cooldownItem, cooldown);
        return InteractionResultHolder.sidedSuccess(weapon, level.isClientSide);
    }

    private static SpellGraph copyGraph(SpellGraph src) {
        SpellGraph g = new SpellGraph();
        for (SpellGraph.Piece p : src.pieces) {
            SpellGraph.Piece c = new SpellGraph.Piece(p.id, p.x, p.y);
            c.link = p.link;
            c.mods.addAll(p.mods);
            g.pieces.add(c);
        }
        return g;
    }

    /** 画布上是否存在某个修饰符（挂在任意效果上） */
    private static boolean graphHasMod(SpellGraph graph, String mod) {
        for (SpellGraph.Piece p : graph.pieces)
            if (SpellGraph.isEffect(p.id) && p.mods.contains(mod)) return true;
        return false;
    }

    /** 绕 Y 轴把方向偏转 degrees 度（分裂射线的散布用） */
    private static Vec3 yawOffset(Vec3 dir, double degrees) {
        double rad = Math.toRadians(degrees);
        double cos = Math.cos(rad), sin = Math.sin(rad);
        return new Vec3(dir.x * cos - dir.z * sin, dir.y, dir.x * sin + dir.z * cos);
    }

    /** 从背包里的充能灵能石板抽取灵能，返回实际抽取量（创造石板不消耗）。
     *  用血灵石板充能时，枪被血灵能浸染（特效强制血红，无法改色）；
     *  浸染过的设备无法再输入普通灵能；血的诅咒期间玩家无法使用普通灵能 */
    public static int drawEnergyFromSlates(Player player, int need, ItemStack gun) {
        if (need <= 0) {
            // 能量已满（如创造枪无限灵能）：背包里有血灵石板时仍执行浸染与诅咒
            if (!player.level().isClientSide && !isBloodTint(gun)) {
                var inv0 = player.getInventory();
                for (int i = 0; i < inv0.getContainerSize(); i++) {
                    ItemStack s = inv0.getItem(i);
                    if (s.getItem() instanceof SpiritSlateItem && SpiritSlateItem.isBlood(s)) {
                        gun.getOrCreateTag().putBoolean("BloodTint", true);
                        BloodCurseHandler.applyTo(player);
                        break;
                    }
                }
            }
            return 0;
        }
        boolean tainted = isBloodTint(gun);
        boolean cursed = player.hasEffect(GoldWorks.BLOOD_CURSE.get());
        int drawn = 0;
        boolean usedBlood = false;
        boolean blockedNormal = false;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && drawn < need; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof CreativeSpiritSlateItem) {
                // 创造灵能石板：灵能源源不断，不消耗（属于普通灵能）
                if (tainted || cursed) {
                    blockedNormal = true;
                    continue;
                }
                drawn += need - drawn;
            } else if (stack.getItem() instanceof SpiritSlateItem) {
                int charge = SpiritSlateItem.getCharge(stack);
                if (charge <= 0) continue;
                if (SpiritSlateItem.isBlood(stack)) {
                    // 血灵石板：任何设备都能输入，输入即浸染
                    int take = Math.min(charge, need - drawn);
                    SpiritSlateItem.setCharge(stack, charge - take);
                    drawn += take;
                    usedBlood = true;
                } else {
                    // 普通灵能：浸染过的设备不吃；诅咒期间用不了
                    if (tainted || cursed) {
                        blockedNormal = true;
                        continue;
                    }
                    int take = Math.min(charge, need - drawn);
                    SpiritSlateItem.setCharge(stack, charge - take);
                    drawn += take;
                }
            }
        }
        if (drawn > 0 && usedBlood) {
            gun.getOrCreateTag().putBoolean("BloodTint", true);
            // 使用血灵能：血的诅咒降临（5 分钟，重复使用刷新）
            if (!player.hasEffect(GoldWorks.BLOOD_CURSE.get())) {
                player.displayClientMessage(
                        Component.translatable("msg.goldworks.blood_curse_applied"), true);
            }
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    GoldWorks.BLOOD_CURSE.get(), 6000, 0, false, true));
        } else if (drawn == 0 && blockedNormal) {
            player.displayClientMessage(Component.translatable(cursed
                    ? "msg.goldworks.blood_curse_normal"
                    : "msg.goldworks.blood_normal_locked"), true);
        }
        return drawn;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        String spell = getSpell(stack);
        tip.add(Component.literal("弹匣: " + countRounds(stack) + " / " + magSize(stack)
                + "（插件 " + pluginTierName(getMagPlugin(stack)) + "）")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal((isBloodTint(stack) ? "血灵能: " : "灵能: ")
                + getEnergy(stack) + " / " + maxEnergy(stack)
                + "（插件 " + pluginTierName(getCorePlugin(stack)) + "）")
                .withStyle(isBloodTint(stack) ? ChatFormatting.DARK_RED : ChatFormatting.GRAY));
        tip.add(Component.literal("染色: " + getColorName(stack))
                .withStyle(colorFormatting(stack)));
        tip.add(Component.translatable("item.goldworks.spirit_gun.desc1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("item.goldworks.spirit_gun.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String spellName(String spell) {
        return switch (spell) {
            case "burn" -> "灼烧弹";
            case "heal" -> "治愈弹";
            case "blink" -> "跃迁弹";
            default -> "灵能弹";
        };
    }

    /** 染色行提示用的聊天配色（跟染色 id 走） */
    public static ChatFormatting colorFormatting(ItemStack gun) {
        return switch (getColorId(gun)) {
            case "red" -> ChatFormatting.RED;
            case "azure" -> ChatFormatting.BLUE;
            case "emerald" -> ChatFormatting.GREEN;
            case "gold" -> ChatFormatting.GOLD;
            default -> ChatFormatting.AQUA;
        };
    }

    // 灵能条：像耐久条一样显示枪内灵能
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getEnergy(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(getEnergy(stack) * 13.0F / maxEnergy(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return getColorRgb(stack);
    }
}

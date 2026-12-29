package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.GoldWorksConfig;
import com.psionics.compat.GoetySoulCompat;
import com.psionics.item.SpiritSlateItem;
import com.psionics.spirit.SpiritAmbientState;
import com.psionics.spirit.SpiritPedestalRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵能台座：上面放灵能石板开始充能。
 *
 * - 充能速度由实际环境灵能决定（基础噪声 + 扩散核心 + 动态层），环境灵能越低充得越慢，
 *   被抽干的地方充不进。附近正在充能的台座变多时，环境灵能会被慢慢抽走（见 SpiritAmbientState）。
 * - 充能模式：通入红石信号，或用灵能权杖潜行右键切换（权杖开关会记住）。
 *   开启后缓慢消耗石板能量，抬升周围环境灵能，可以突破 100 上限。
 */
public class SpiritPedestalBlockEntity extends BlockEntity {

    public static final int SLATE_CAPACITY = 10_000;     // 石板存灵上限
    public static final int CHARGE_DIVISOR = 5;          // 充能速率 = 环境灵能 / 5（每 tick）
    private static final int BOOST_ENERGY_PER_TICK = 5;  // 充能模式每 tick 消耗的石板能量
    private static final int DRAW_TO_EMITTER_PER_SECOND = 100; // 相邻发射器每秒抽取的石板能量

    private ItemStack slate = ItemStack.EMPTY;
    // 展示台功能：顶面上展示的任意物品（与充能石板互不干扰）
    private ItemStack display = ItemStack.EMPTY;
    // 灵能权杖开启的充能模式（红石信号是临时条件，这里是开关）
    private boolean boostLatch = false;
    // 缓存上一 tick 的充能状态，变化时才更新登记表
    private boolean wasCharging = false;
    // 图腾充能的灵能余数（灵能按配置比例换灵魂能量，不足换 1 点的部分攒着）
    private int soulCarry = 0;
    // 上一秒供能抽走的能量（供能优先：充能让路，两者共享环境灵能带宽）
    private int lastSupplyPerSecond = 0;

    public SpiritPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_PEDESTAL_BE.get(), pos, state);
    }

    public ItemStack getSlate() {
        return slate;
    }

    public ItemStack getDisplay() {
        return display;
    }

    public void setDisplay(ItemStack stack) {
        this.display = stack;
        syncClient();
        setChanged();
    }

    /** 展示物悬浮高度档位（渲染 y 坐标），权杖潜行右键循环调整 */
    public static final float[] DISPLAY_HEIGHTS = {1.15F, 1.35F, 1.55F, 1.75F};
    private int displayHeightIndex = 1; // 默认 1.35

    public float getDisplayHeight() {
        return DISPLAY_HEIGHTS[displayHeightIndex];
    }

    /** 循环切换展示高度，返回新高度 */
    public float cycleDisplayHeight() {
        displayHeightIndex = (displayHeightIndex + 1) % DISPLAY_HEIGHTS.length;
        syncClient();
        setChanged();
        return getDisplayHeight();
    }

    public boolean isBoostLatch() {
        return boostLatch;
    }

    /** 灵能权杖潜行右键：切换充能模式，返回切换后的状态 */
    public boolean toggleBoost() {
        boostLatch = !boostLatch;
        syncClient();
        setChanged();
        return boostLatch;
    }

    public void setSlate(ItemStack stack) {
        this.slate = stack;
        syncClient();
        setChanged();
    }

    /** 实际环境灵能（含动态层），给界面和调试用 */
    public int effectiveAmbient() {
        if (!(level instanceof ServerLevel serverLevel)) return 0;
        return SpiritAmbientState.effectiveEnergy(serverLevel, worldPosition.getX(), worldPosition.getZ());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritPedestalBlockEntity be) {
        boolean hasSlate = !be.slate.isEmpty();
        boolean boostActive = hasSlate && (be.boostLatch || level.hasNeighborSignal(pos));

        // 石板充能：环境灵能越高充得越快，被抽干就充不进
        // 充能模式开启时不充能（充能与释放互斥，避免一边充一边放）
        // 供能优先：上一秒供能抽走多少，充能速率就减多少（共享环境灵能带宽），负载一高石板会见底
        // 配置可关：关闭后供能期间完全不充能，供能停止才继续充
        if (hasSlate && !boostActive) {
            int charge = SpiritSlateItem.getCharge(be.slate);
            if (charge < SLATE_CAPACITY) {
                int supplyDrain = be.lastSupplyPerSecond;
                int rate;
                if (supplyDrain > 0 && !GoldWorksConfig.PEDESTAL_CHARGE_WHILE_SUPPLY.get()) {
                    rate = 0;
                } else {
                    rate = Math.max(0, be.effectiveAmbient() / CHARGE_DIVISOR - supplyDrain / 20);
                }
                if (rate > 0) {
                    SpiritSlateItem.setCharge(be.slate, charge + Math.min(rate, SLATE_CAPACITY - charge));
                    // 血灵之森：充进去的是血灵能，石板永久变成血灵石板
                    if (!SpiritSlateItem.isBlood(be.slate)
                            && level.getBiome(pos).is(new net.minecraft.resources.ResourceLocation("goldworks", "blood_spirit_forest"))) {
                        SpiritSlateItem.markBlood(be.slate);
                    }
                    be.setChanged();
                }
            }
        }

        // 血灵石板改地：只在充能模式下进行，把附近区域变成血灵之森，直到石板血灵能耗尽

        // 充能模式：缓慢消耗石板能量，抬升环境灵能（可突破 100）
        if (boostActive) {
            int charge = SpiritSlateItem.getCharge(be.slate);
            if (charge > 0) {
                SpiritSlateItem.setCharge(be.slate, Math.max(0, charge - BOOST_ENERGY_PER_TICK));
                be.setChanged();
                SpiritAmbientState ambient = SpiritAmbientState.get(level);
                if (ambient != null && level.getGameTime() % 20 == 0) {
                    ambient.addBoost(pos.getX(), pos.getZ(), SpiritAmbientState.BOOST_PER_SECOND);
                }
                // 灵气光点往上飘
                if (level.getGameTime() % 10 == 0) {
                    ((ServerLevel) level).sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                            2, 0.3, 0.2, 0.3, 0.0);
                    ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD,
                            pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                            1, 0.2, 0.1, 0.2, 0.01);
                }
                // 血灵石板改地：充能模式下每秒波前向外扩一格
                if (SpiritSlateItem.isBlood(be.slate) && level.getGameTime() % 20L == 0L) {
                    be.convertNearbyBiomes((ServerLevel) level);
                }
            }
        }

        // 相邻发射器自动抽能：每秒从石板抽 100 点喂给旁边（六面）的术式发射器
        if (hasSlate && level.getGameTime() % 20L == 0L) {
            int suppliedThisSecond = 0;
            int charge = SpiritSlateItem.getCharge(be.slate);
            if (charge > 0) {
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    if (!(level.getBlockEntity(pos.relative(dir)) instanceof SpellEmitterBlockEntity emitter)) continue;
                    int need = emitter.getCapacity() - emitter.getEnergy();
                    if (need <= 0) continue;
                    // 浸染过的发射器无法再输入普通灵能，只有血灵石板能喂
                    if (emitter.isBloodTint() && !SpiritSlateItem.isBlood(be.slate)) continue;
                    int give = Math.min(Math.min(charge, need), DRAW_TO_EMITTER_PER_SECOND);
                    emitter.setEnergy(emitter.getEnergy() + give);
                    // 血灵石板供能：发射器被血灵能浸染，特效强制血红
                    if (SpiritSlateItem.isBlood(be.slate)) {
                        emitter.setBloodTint(true);
                        // 自动装置使用血灵能：附近玩家同样沾染血的诅咒
                        com.psionics.spirit.BloodCurseHandler.applyToNearby((ServerLevel) level,
                                emitter.getBlockPos().getCenter(), 32.0);
                    }
                    SpiritSlateItem.setCharge(be.slate, charge - give);
                    be.setChanged();
                    suppliedThisSecond += give;
                    // 灵气光点飘向发射器
                    ((ServerLevel) level).sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                            emitter.getBlockPos().getX() + 0.5, emitter.getBlockPos().getY() + 0.5,
                            emitter.getBlockPos().getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.0);
                    break; // 一次只喂一台
                }
            }
            be.lastSupplyPerSecond = suppliedThisSecond;
        }

        // 展示物是诡厄巫法图腾时：环境灵能按配置比例转成灵魂能量充入（充能模式开启时不充）
        if (!be.display.isEmpty() && !boostActive
                && GoetySoulCompat.isTotem(be.display) && !GoetySoulCompat.isFull(be.display)) {
            double rate = GoetySoulCompat.convertRate();
            if (rate > 0) {
                be.soulCarry += be.effectiveAmbient() / CHARGE_DIVISOR;
                int souls = (int) (be.soulCarry * rate);
                if (souls > 0) {
                    be.soulCarry = (int) (be.soulCarry - souls / rate);
                    if (GoetySoulCompat.addSouls(be.display, souls) > 0) {
                        be.setChanged();
                        if (level.getGameTime() % 20L == 0L) {
                            be.syncClient();
                            ((ServerLevel) level).sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,
                                    pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                                    1, 0.2, 0.2, 0.2, 0.01);
                        }
                    }
                }
            }
        }

        // 登记正在充能的状态（供环境灵能消耗统计）
        boolean charging = hasSlate && SpiritSlateItem.getCharge(be.slate) < SLATE_CAPACITY;
        if (charging != be.wasCharging) {
            be.wasCharging = charging;
            SpiritPedestalRegistry.setCharging(level, pos, charging);
        }
    }

    private void syncClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    // ===== 血灵石板改地：把附近区域强制变成血灵之森 =====
    public static final int CONVERT_RADIUS = 32;          // 转换半径（方块）
    public static final int CONVERT_COST_PER_CHUNK = 50;  // 每转换一个区块消耗的血灵能
    private final java.util.Set<Long> convertedChunks = new java.util.HashSet<>();
    // 改地波前半径（方块）：每秒向外扩 1 格，波及范围内群系改为血灵之森
    private int convertFrontRadius = 0;
    // 群系 Holder 缓存（解析一次）；最近一圈转化结果（透镜诊断用）
    private static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> bloodHolder = null;
    private String lastConvertNote = "";

    /** biomes 字段是私有的：开发环境叫 biomes，正式环境叫 f_187995_；1.20.1 声明类型是 PalettedContainerRO（只读接口），不是 PalettedContainer */
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static java.lang.reflect.Field biomeContainerField = null;

    private static java.lang.reflect.Field getBiomeContainerField(net.minecraft.world.level.chunk.LevelChunkSection sample) {
        if (biomeContainerField == null) {
            // 快速路径：按名字定位，类型用 isAssignableFrom 兼容 PalettedContainerRO 声明
            for (java.lang.reflect.Field f : net.minecraft.world.level.chunk.LevelChunkSection.class.getDeclaredFields()) {
                if (net.minecraft.world.level.chunk.PalettedContainerRO.class.isAssignableFrom(f.getType())
                        && (f.getName().equals("biomes") || f.getName().equals("f_187995_"))) {
                    f.setAccessible(true);
                    biomeContainerField = f;
                    break;
                }
            }
            // 兜底：与映射无关的内容采样——值是 PalettedContainer 且取出元素是 Holder（群系）；
            // 方块容器（states）取出的是 BlockState，不会被误认
            if (biomeContainerField == null && sample != null) {
                for (java.lang.reflect.Field f : net.minecraft.world.level.chunk.LevelChunkSection.class.getDeclaredFields()) {
                    try {
                        f.setAccessible(true);
                        Object v = f.get(sample);
                        if (v instanceof net.minecraft.world.level.chunk.PalettedContainer<?>
                                && ((net.minecraft.world.level.chunk.PalettedContainer<?>) v).get(0, 0, 0)
                                        instanceof net.minecraft.core.Holder) {
                            biomeContainerField = f;
                            break;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            if (biomeContainerField != null) {
                LOGGER.info("群系容器字段定位成功：{}", biomeContainerField.getName());
            }
        }
        return biomeContainerField;
    }

    // ===== 感染树木：波前经过的区块里，其他树木强制转化为血灵木 =====
    /** 原木/树叶 → 血灵木 的转换表；值返回目标方块状态（保留原朝向、树叶属性） */
    private static final java.util.Map<net.minecraft.world.level.block.Block,
            java.util.function.UnaryOperator<BlockState>> TREE_CONVERSIONS = buildTreeConversions();

    private static java.util.Map<net.minecraft.world.level.block.Block,
            java.util.function.UnaryOperator<BlockState>> buildTreeConversions() {
        java.util.Map<net.minecraft.world.level.block.Block, java.util.function.UnaryOperator<BlockState>> m = new java.util.HashMap<>();
        // 原版八种树的原木与树叶，加上本模组的生灵木（感染后连生灵树也变血灵木）
        net.minecraft.world.level.block.Block[] logs = {
                net.minecraft.world.level.block.Blocks.OAK_LOG,
                net.minecraft.world.level.block.Blocks.BIRCH_LOG,
                net.minecraft.world.level.block.Blocks.SPRUCE_LOG,
                net.minecraft.world.level.block.Blocks.JUNGLE_LOG,
                net.minecraft.world.level.block.Blocks.ACACIA_LOG,
                net.minecraft.world.level.block.Blocks.DARK_OAK_LOG,
                net.minecraft.world.level.block.Blocks.CHERRY_LOG,
                net.minecraft.world.level.block.Blocks.MANGROVE_LOG,
                GoldWorks.SPIRIT_LOG.get() };
        for (net.minecraft.world.level.block.Block b : logs) m.put(b, s -> copyProps(s, GoldWorks.BLOOD_LOG.get()));
        net.minecraft.world.level.block.Block[] leaves = {
                net.minecraft.world.level.block.Blocks.OAK_LEAVES,
                net.minecraft.world.level.block.Blocks.BIRCH_LEAVES,
                net.minecraft.world.level.block.Blocks.SPRUCE_LEAVES,
                net.minecraft.world.level.block.Blocks.JUNGLE_LEAVES,
                net.minecraft.world.level.block.Blocks.ACACIA_LEAVES,
                net.minecraft.world.level.block.Blocks.DARK_OAK_LEAVES,
                net.minecraft.world.level.block.Blocks.CHERRY_LEAVES,
                net.minecraft.world.level.block.Blocks.MANGROVE_LEAVES,
                net.minecraft.world.level.block.Blocks.AZALEA_LEAVES,
                net.minecraft.world.level.block.Blocks.FLOWERING_AZALEA_LEAVES,
                GoldWorks.SPIRIT_LEAVES.get() };
        for (net.minecraft.world.level.block.Block b : leaves) m.put(b, s -> copyProps(s, GoldWorks.BLOOD_LEAVES.get()));
        return m;
    }

    /** 把旧状态里目标方块也有的属性原样带过去（原木的 axis、树叶的 distance/persistent/waterlogged） */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState copyProps(BlockState old, net.minecraft.world.level.block.Block target) {
        BlockState r = target.defaultBlockState();
        for (net.minecraft.world.level.block.state.properties.Property p : old.getProperties()) {
            if (r.hasProperty(p)) r = r.setValue(p, (Comparable) old.getValue(p));
        }
        return r;
    }

    /** 扫描一个区块，把波前半径内的原版树与生灵树转化为血灵木（只处理非空截面，转换后无原版树可再扫，开销收敛） */
    private static void convertVanillaTrees(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk,
                                            double centerX, double centerZ, int frontRadius) {
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        int minY = chunk.getMinBuildHeight();
        net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
        java.util.List<BlockPos> toConvert = new java.util.ArrayList<>();
        for (int si = 0; si < sections.length; si++) {
            net.minecraft.world.level.chunk.LevelChunkSection section = sections[si];
            if (section == null || section.hasOnlyAir()) continue;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        BlockState st = section.getBlockState(x, y, z);
                        if (!TREE_CONVERSIONS.containsKey(st.getBlock())) continue;
                        BlockPos wp = new BlockPos(baseX + x, minY + si * 16 + y, baseZ + z);
                        double ddx = wp.getX() + 0.5 - centerX, ddz = wp.getZ() + 0.5 - centerZ;
                        if (ddx * ddx + ddz * ddz > (double) frontRadius * frontRadius) continue;
                        toConvert.add(wp);
                    }
                }
            }
        }
        for (BlockPos wp : toConvert) {
            BlockState st = level.getBlockState(wp);
            java.util.function.UnaryOperator<BlockState> fn = TREE_CONVERSIONS.get(st.getBlock());
            if (fn != null) level.setBlock(wp, fn.apply(st), 2);
        }
    }

    /** 每 1 秒调用一次（充能模式 + 血灵石板）：波前半径每秒向外扩 1 格，波及的群系改成血灵之森，按区块扣血灵能 */
    private void convertNearbyBiomes(ServerLevel serverLevel) {
        if (convertFrontRadius >= CONVERT_RADIUS) {
            lastConvertNote = "扩散完成，范围内均已是血灵之森";
            return;
        }
        int charge = SpiritSlateItem.getCharge(slate);
        if (charge < CONVERT_COST_PER_CHUNK) {
            lastConvertNote = "血灵能不足";
            return; // 血灵能不够，波前暂停扩张（已扩区域保持不变）
        }

        // 群系 Holder 只解析一次并缓存；失败时记录原因，透镜可见
        if (bloodHolder == null) {
            try {
                bloodHolder = serverLevel.registryAccess()
                        .registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                        .getHolderOrThrow(com.psionics.world.GoldWorksRegion.BLOOD_SPIRIT_FOREST);
            } catch (Exception e) {
                lastConvertNote = "群系获取失败:" + e.getClass().getSimpleName();
                LOGGER.error("血灵石板改地失败：群系 Holder 获取异常", e);
                return;
            }
        }
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> blood = bloodHolder;

        // 取中心区块的一个非空截面作为反射内容采样的样本（仅在按名字定位失败时使用）
        net.minecraft.world.level.chunk.LevelChunkSection sampleSection = null;
        for (net.minecraft.world.level.chunk.LevelChunkSection s : serverLevel.getChunk(worldPosition.getX() >> 4, worldPosition.getZ() >> 4).getSections()) {
            if (s != null) {
                sampleSection = s;
                break;
            }
        }
        java.lang.reflect.Field biomeField = getBiomeContainerField(sampleSection);
        if (biomeField == null) {
            lastConvertNote = "容器字段缺失";
            LOGGER.error("血灵石板改地失败：找不到 LevelChunkSection 的群系容器字段");
            return;
        }

        int cx = worldPosition.getX() >> 4, cz = worldPosition.getZ() >> 4;
        int r = Math.max(1, CONVERT_RADIUS >> 4);
        int newFront = convertFrontRadius + 1;
        double centerX = worldPosition.getX() + 0.5, centerZ = worldPosition.getZ() + 0.5;
        java.util.List<net.minecraft.world.level.chunk.ChunkAccess> converted = new java.util.ArrayList<>();
        java.util.Set<Long> chargedThisPass = new java.util.HashSet<>();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                long key = ((long) (cx + dx) << 32) | ((cz + dz) & 0xFFFFFFFFL);
                net.minecraft.world.level.chunk.LevelChunk chunk = serverLevel.getChunk(cx + dx, cz + dz);
                boolean chunkTouched = false;
                try {
                    net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
                    int minY = chunk.getMinBuildHeight();
                    for (int si = 0; si < sections.length; si++) {
                        net.minecraft.world.level.chunk.LevelChunkSection section = sections[si];
                        if (section == null) continue;
                        @SuppressWarnings("unchecked")
                        net.minecraft.world.level.chunk.PalettedContainer<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> biomes =
                                (net.minecraft.world.level.chunk.PalettedContainer<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>) biomeField.get(section);
                        int baseY = minY + si * 16;
                        for (int gx = 0; gx < 4; gx++) {
                            for (int gy = 0; gy < 4; gy++) {
                                for (int gz = 0; gz < 4; gz++) {
                                    // 群系按 4×4×4 网格存储，用网格单元中心到台座的水平距离判断是否在波前内
                                    double wx = (cx + dx) * 16 + gx * 4 + 2;
                                    double wz = (cz + dz) * 16 + gz * 4 + 2;
                                    double ddx = wx - centerX, ddz = wz - centerZ;
                                    if (ddx * ddx + ddz * ddz > (double) newFront * newFront) continue;
                                    if (biomes.get(gx, gy, gz).is(com.psionics.world.GoldWorksRegion.BLOOD_SPIRIT_FOREST)) continue;
                                    // 该区块首次写入新群系时扣一次血灵能
                                    if (!chargedThisPass.contains(key)) {
                                        int cur = SpiritSlateItem.getCharge(slate);
                                        if (cur < CONVERT_COST_PER_CHUNK) {
                                            lastConvertNote = "血灵能不足";
                                            return; // 波前保持不动，已扩区域保持不变
                                        }
                                        SpiritSlateItem.setCharge(slate, cur - CONVERT_COST_PER_CHUNK);
                                        chargedThisPass.add(key);
                                        convertedChunks.add(key);
                                    }
                                    biomes.set(gx, gy, gz, blood);
                                    chunkTouched = true;
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    lastConvertNote = "写入失败:" + e.getClass().getSimpleName();
                    LOGGER.error("血灵石板改地失败：群系容器写入异常", e);
                    return;
                }
                if (chunkTouched) {
                    chunk.setUnsaved(true);
                    converted.add(chunk);
                    // 感染波前经过的区块：范围内的其他树木强制转化为血灵木
                    convertVanillaTrees(serverLevel, chunk, centerX, centerZ, newFront);
                }
            }
        }
        // 本圈全部写完，波前推进一格
        convertFrontRadius = newFront;
        // 关键：把改过的区块群系重发给客户端，否则玩家原地看不到草色变化
        if (!converted.isEmpty()) {
            serverLevel.getChunkSource().chunkMap.resendBiomesForChunks(converted);
        }
        setChanged();
        lastConvertNote = "波前半径 " + convertFrontRadius + "/" + CONVERT_RADIUS + " 格";
        for (net.minecraft.world.entity.player.Player p : serverLevel.players()) {
            if (p.blockPosition().distSqr(worldPosition) <= 64 * 64) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "§4血灵之森扩散中：半径 " + convertFrontRadius + "/" + CONVERT_RADIUS + " 格（剩余血灵能 " + SpiritSlateItem.getCharge(slate) + "）"), true);
            }
        }
    }

    /** 透镜诊断：手持透镜对准台座时显示改地进度（服务端调用，无血灵石板返回 null） */
    public net.minecraft.network.chat.Component conversionStatus() {
        if (slate.isEmpty() || !SpiritSlateItem.isBlood(slate)) return null;
        int charge = SpiritSlateItem.getCharge(slate);
        boolean boost = boostLatch || (level != null && level.hasNeighborSignal(worldPosition));
        net.minecraft.ChatFormatting statusColor;
        String status;
        if (!boost) {
            status = "未开充能模式";
            statusColor = net.minecraft.ChatFormatting.GRAY;
        } else if (charge < CONVERT_COST_PER_CHUNK && convertFrontRadius < CONVERT_RADIUS) {
            status = "血灵能不足";
            statusColor = net.minecraft.ChatFormatting.DARK_RED;
        } else if (convertFrontRadius >= CONVERT_RADIUS) {
            status = "已完成";
            statusColor = net.minecraft.ChatFormatting.GREEN;
        } else {
            status = "扩散中";
            statusColor = net.minecraft.ChatFormatting.RED;
        }
        return net.minecraft.network.chat.Component.literal("改地 半径 " + convertFrontRadius + "/" + CONVERT_RADIUS + " 格 · ")
                .withStyle(net.minecraft.ChatFormatting.DARK_RED)
                .append(net.minecraft.network.chat.Component.literal(status).withStyle(statusColor))
                .append(net.minecraft.network.chat.Component.literal(" · 血灵能 " + charge)
                        .withStyle(net.minecraft.ChatFormatting.DARK_RED))
                .append(lastConvertNote.isEmpty()
                        ? net.minecraft.network.chat.Component.empty()
                        : net.minecraft.network.chat.Component.literal(" · " + lastConvertNote)
                                .withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        updateRegistry();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null) SpiritPedestalRegistry.setCharging(level, worldPosition, false);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) SpiritPedestalRegistry.setCharging(level, worldPosition, false);
    }

    private void updateRegistry() {
        if (level == null || level.isClientSide) return;
        boolean charging = !slate.isEmpty() && SpiritSlateItem.getCharge(slate) < SLATE_CAPACITY;
        wasCharging = charging;
        SpiritPedestalRegistry.setCharging(level, worldPosition, charging);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put("Slate", slate.save(new CompoundTag()));
        tag.put("Display", display.save(new CompoundTag()));
        tag.putInt("DisplayHeight", displayHeightIndex);
        tag.putBoolean("BoostLatch", boostLatch);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Slate", slate.save(new CompoundTag()));
        tag.put("Display", display.save(new CompoundTag()));
        tag.putInt("DisplayHeight", displayHeightIndex);
        tag.putBoolean("BoostLatch", boostLatch);
        tag.putInt("SoulCarry", soulCarry);
        long[] converted = convertedChunks.stream().mapToLong(Long::longValue).toArray();
        tag.putLongArray("ConvertedChunks", converted);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        slate = ItemStack.of(tag.getCompound("Slate"));
        display = ItemStack.of(tag.getCompound("Display"));
        displayHeightIndex = Math.floorMod(tag.getInt("DisplayHeight"), DISPLAY_HEIGHTS.length);
        boostLatch = tag.getBoolean("BoostLatch");
        soulCarry = tag.getInt("SoulCarry");
        convertedChunks.clear();
        for (long k : tag.getLongArray("ConvertedChunks")) convertedChunks.add(k);
    }
}

package com.psionics.jade;

import com.psionics.GoldWorks;
import com.psionics.block.GoldCoinGeneratorBlock;
import com.psionics.block.GoldCoinMelterBlock;
import com.psionics.block.GoldCoinMintBlock;
import com.psionics.block.GoldFurnaceBlock;
import com.psionics.block.GoldDrawerBlock;
import com.psionics.block.GoldFluidTankBlock;
import com.psionics.block.GoldVaultBlock;
import com.psionics.block.SpiritBookshelfBlock;
import com.psionics.block.SpiritCatalyzerBlock;
import com.psionics.block.SpiritDiffuserBlock;
import com.psionics.block.SpiritInjectorBlock;
import com.psionics.block.SpiritPedestalBlock;
import com.psionics.block.SpiritRestorerBlock;
import com.psionics.block.SpiritSolidifierBlock;
import com.psionics.block.SpiritCrusherBlock;
import com.psionics.block.SpellEmitterBlock;
import com.psionics.block.SpellRelayBlock;
import com.psionics.block.SpiritSpringBlock;
import com.psionics.block.SpringEmbryoBlock;
import com.psionics.blockentity.GoldCoinGeneratorBlockEntity;
import com.psionics.blockentity.GoldCoinMelterBlockEntity;
import com.psionics.blockentity.GoldCoinMintBlockEntity;
import com.psionics.blockentity.GoldFurnaceBlockEntity;
import com.psionics.blockentity.GoldDrawerBlockEntity;
import com.psionics.blockentity.GoldFluidTankBlockEntity;
import com.psionics.blockentity.GoldVaultBlockEntity;
import com.psionics.blockentity.SpiritBookshelfBlockEntity;
import com.psionics.blockentity.SpiritCatalyzerBlockEntity;
import com.psionics.blockentity.SpiritDiffuserBlockEntity;
import com.psionics.blockentity.SpiritInjectorBlockEntity;
import com.psionics.blockentity.SpiritPedestalBlockEntity;
import com.psionics.blockentity.SpiritRestorerBlockEntity;
import com.psionics.blockentity.SpiritSolidifierBlockEntity;
import com.psionics.blockentity.SpiritCrusherBlockEntity;
import com.psionics.blockentity.SpellEmitterBlockEntity;
import com.psionics.blockentity.SpellRelayBlockEntity;
import com.psionics.blockentity.SpiritSpringBlockEntity;
import com.psionics.blockentity.SpringEmbryoBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade（玉）兼容插件：准星对准本模组机器与装置时，
 * 悬浮提示里显示工作状态、进度、能量与存储。注解值 "jade" 表示仅在装了 Jade 时加载本插件。
 * 覆盖：金币生成机/熔币机/铸币机/金炉、灵能粉碎机/催化机/还原机/固化机、
 * 注入石板/涌泉原胚/涌泉/扩散核心/台座/书架、术式发射器/中继器、储罐/金库/抽屉。
 */
@WailaPlugin("jade")
public class GoldWorksJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        Class<?>[] bes = {
                SpiritInjectorBlockEntity.class, SpringEmbryoBlockEntity.class,
                SpiritDiffuserBlockEntity.class, SpiritSpringBlockEntity.class,
                SpiritBookshelfBlockEntity.class,
                GoldCoinGeneratorBlockEntity.class, GoldCoinMelterBlockEntity.class,
                GoldCoinMintBlockEntity.class, GoldFurnaceBlockEntity.class,
                SpiritCrusherBlockEntity.class, SpiritCatalyzerBlockEntity.class,
                SpiritRestorerBlockEntity.class, SpiritSolidifierBlockEntity.class,
                SpiritPedestalBlockEntity.class,
                SpellEmitterBlockEntity.class, SpellRelayBlockEntity.class,
                com.psionics.blockentity.SpellRelayMultiBlockEntity.class,
                GoldFluidTankBlockEntity.class, GoldVaultBlockEntity.class,
                GoldDrawerBlockEntity.class,
        };
        for (Class<?> be : bes) {
            registration.registerBlockDataProvider(ServerDataProvider.INSTANCE,
                    be.asSubclass(BlockEntity.class));
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        Class<?>[] blocks = {
                SpiritInjectorBlock.class, SpringEmbryoBlock.class,
                SpiritDiffuserBlock.class, SpiritSpringBlock.class,
                GoldCoinGeneratorBlock.class, GoldCoinMelterBlock.class,
                GoldCoinMintBlock.class, GoldFurnaceBlock.class,
                SpiritCrusherBlock.class, SpiritCatalyzerBlock.class,
                SpiritRestorerBlock.class, SpiritSolidifierBlock.class,
                SpiritPedestalBlock.class,
                SpellEmitterBlock.class, SpellRelayBlock.class,
                com.psionics.block.SpellRelayMultiBlock.class,
                GoldFluidTankBlock.class, GoldVaultBlock.class,
                GoldDrawerBlock.class,
        };
        for (Class<?> block : blocks) {
            registration.registerBlockComponent(BlockTooltipProvider.INSTANCE,
                    block.asSubclass(net.minecraft.world.level.block.Block.class));
        }
        // 书架方块类实现了神化接口，没装神化时不能触碰该类
        if (GoldWorks.HAS_APOTHEOSIS) {
            registration.registerBlockComponent(BlockTooltipProvider.INSTANCE, SpiritBookshelfBlock.class);
        }
    }

    /** 服务端：把机器的实时状态写进 Jade 的同步数据 */
    public static class ServerDataProvider implements IServerDataProvider<BlockAccessor> {
        public static final ServerDataProvider INSTANCE = new ServerDataProvider();

        @Override
        public ResourceLocation getUid() {
            return new ResourceLocation(GoldWorks.MODID, "server_data");
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be instanceof SpiritInjectorBlockEntity injector) {
                tag.putString("Machine", "injector");
                BlockPos bound = injector.getBoundPedestal();
                if (bound != null) {
                    tag.putLong("Bound", bound.asLong());
                    tag.putInt("Cooldown", injector.getCooldown());
                    tag.putInt("Interval", SpiritInjectorBlockEntity.CONVERT_INTERVAL);
                    tag.putBoolean("Convertible", injector.isConvertible(accessor.getLevel()));
                }
            } else if (be instanceof SpringEmbryoBlockEntity embryo) {
                tag.putString("Machine", "embryo");
                tag.putInt("Progress", embryo.getEvolveProgress());
                tag.putInt("Total", SpringEmbryoBlockEntity.EVOLVE_TICKS);
                tag.putString("Source", embryo.getSourceId());
            } else if (be instanceof SpiritSpringBlockEntity spring) {
                tag.putString("Machine", "spring");
                tag.putString("Source", spring.getSourceId());
                tag.putBoolean("IsVein", spring.isVein());
                tag.putInt("Abundance", spring.getAbundance());
            } else if (be instanceof SpiritDiffuserBlockEntity diffuser) {
                tag.putString("Machine", "diffuser");
                tag.putInt("Dust", diffuser.getDust());
                tag.putInt("Capacity", SpiritDiffuserBlockEntity.CAPACITY);
            } else if (be instanceof SpiritBookshelfBlockEntity shelf) {
                tag.putString("Machine", "bookshelf");
                tag.putInt("Preset", shelf.getPreset());
                tag.putInt("Energy", shelf.getEnergy());
                tag.putInt("Capacity", SpiritBookshelfBlockEntity.CAPACITY);
            } else if (be instanceof GoldCoinGeneratorBlockEntity gen) {
                tag.putString("Machine", "generator");
                tag.putInt("Energy", gen.getEnergyStored());
                tag.putInt("Capacity", GoldCoinGeneratorBlockEntity.CAPACITY);
            } else if (be instanceof GoldCoinMelterBlockEntity melter) {
                tag.putString("Machine", "melter");
                putMachineData(tag, melter.get(0), melter.get(1), melter.get(3), melter.get(4));
                putFluid(tag, melter.getTank());
            } else if (be instanceof GoldCoinMintBlockEntity mint) {
                tag.putString("Machine", "mint");
                putMachineData(tag, mint.get(0), mint.get(1), mint.get(3), mint.get(4));
                putFluid(tag, mint.getTank());
            } else if (be instanceof GoldFurnaceBlockEntity furnace) {
                tag.putString("Machine", "furnace");
                tag.putInt("Progress", furnace.get(0));
                tag.putInt("Total", furnace.get(1));
                tag.putInt("Burn", furnace.get(2));
                tag.putInt("BurnTotal", furnace.get(3));
            } else if (be instanceof SpiritCrusherBlockEntity crusher) {
                tag.putString("Machine", "crusher");
                putMachineData(tag, crusher.get(0), crusher.get(1), crusher.get(2), crusher.get(3));
            } else if (be instanceof SpiritCatalyzerBlockEntity catalyzer) {
                tag.putString("Machine", "catalyzer");
                putMachineData(tag, catalyzer.get(0), catalyzer.get(1), catalyzer.get(2), catalyzer.get(3));
            } else if (be instanceof SpiritRestorerBlockEntity restorer) {
                tag.putString("Machine", "restorer");
                putMachineData(tag, restorer.get(0), restorer.get(1), restorer.get(2), restorer.get(3));
            } else if (be instanceof SpiritSolidifierBlockEntity solidifier) {
                tag.putString("Machine", "solidifier");
                tag.putInt("Progress", solidifier.get(0));
                tag.putInt("Total", solidifier.get(1));
                tag.putInt("Energy", solidifier.get(3));
                putFluid(tag, solidifier.getTank());
            } else if (be instanceof SpiritPedestalBlockEntity pedestal) {
                tag.putString("Machine", "pedestal");
                tag.putBoolean("Boost", pedestal.isBoostLatch());
                tag.putInt("Ambient", pedestal.effectiveAmbient());
                if (!pedestal.getSlate().isEmpty()) {
                    tag.putString("SlateName", pedestal.getSlate().getHoverName().getString());
                    tag.putInt("SlateCharge", com.psionics.item.SpiritSlateItem.getCharge(pedestal.getSlate()));
                }
                // 展示物信息：名称 + 能量描述（图腾/石板/武器/魔力石板/FE 电池等）
                if (!pedestal.getDisplay().isEmpty()) {
                    tag.putString("DisplayName", pedestal.getDisplay().getHoverName().getString());
                    String energy = ItemEnergyInfo.describe(pedestal.getDisplay());
                    if (energy != null) {
                        tag.putString("ItemEnergy", energy);
                    }
                }
            } else if (be instanceof SpellEmitterBlockEntity emitter) {
                tag.putString("Machine", "emitter");
                tag.putInt("Energy", emitter.getEnergy());
                tag.putInt("Capacity", emitter.getCapacity());
                tag.putBoolean("BloodTint", emitter.isBloodTint());
                tag.putString("Round", emitter.getRound().isEmpty() ? ""
                        : emitter.getRound().getHoverName().getString());
                tag.putInt("Amplifiers", emitter.getAmplifiers());
                BlockPos bound = emitter.getBoundPos();
                tag.putLong("Bound", bound == null ? -1L : bound.asLong());
            } else if (be instanceof SpellRelayBlockEntity relay) {
                tag.putString("Machine", "relay");
                BlockPos bound = relay.getBoundPos();
                tag.putLong("Bound", bound == null ? -1L : bound.asLong());
            } else if (be instanceof com.psionics.blockentity.SpellRelayMultiBlockEntity multi) {
                tag.putString("Machine", "relay_multi");
                tag.putInt("TargetCount", multi.getTargetCount());
                tag.putInt("MaxTargets", com.psionics.blockentity.SpellRelayMultiBlockEntity.MAX_TARGETS);
                for (int i = 0; i < multi.getBoundPositions().size(); i++) {
                    tag.putLong("Target" + i, multi.getBoundPositions().get(i).asLong());
                }
            } else if (be instanceof GoldFluidTankBlockEntity tank) {
                tag.putString("Machine", "tank");
                var fluid = tank.getTank().getFluid();
                tag.putString("Fluid", fluid.isEmpty() ? "" : fluid.getDisplayName().getString());
                tag.putInt("FluidAmt", tank.getTank().getFluidAmount());
                tag.putInt("FluidCap", tank.getGroupCapacity());
            } else if (be instanceof GoldVaultBlockEntity vault) {
                tag.putString("Machine", "vault");
                int used = 0, total = 0, slots = vault.getItems().getSlots();
                for (int i = 0; i < slots; i++) {
                    var s = vault.getItems().getStackInSlot(i);
                    if (!s.isEmpty()) {
                        used++;
                        total += s.getCount();
                    }
                }
                tag.putInt("Used", used);
                tag.putInt("Total", total);
                tag.putInt("Slots", slots);
            } else if (be instanceof GoldDrawerBlockEntity drawer) {
                tag.putString("Machine", "drawer");
                tag.putString("Item", drawer.getStored().isEmpty() ? ""
                        : drawer.getStored().getHoverName().getString());
                tag.putInt("Count", drawer.getCount());
            }
        }

        /** 通用机器数据：进度/总量/存电/容量 */
        private void putMachineData(CompoundTag tag, int progress, int total, int energy, int capacity) {
            tag.putInt("Progress", progress);
            tag.putInt("Total", total);
            tag.putInt("Energy", energy);
            tag.putInt("Capacity", capacity);
        }

        /** 液体数据：名称/液量/容量 */
        private void putFluid(CompoundTag tag, net.minecraftforge.fluids.capability.templates.FluidTank tank) {
            if (tank.getFluid().isEmpty()) return;
            tag.putString("Fluid", tank.getFluid().getDisplayName().getString());
            tag.putInt("FluidAmt", tank.getFluidAmount());
            tag.putInt("FluidCap", tank.getCapacity());
        }
    }

    /** 客户端：把同步来的状态渲染成悬浮提示行 */
    public static class BlockTooltipProvider implements IBlockComponentProvider {
        public static final BlockTooltipProvider INSTANCE = new BlockTooltipProvider();

        @Override
        public ResourceLocation getUid() {
            return new ResourceLocation(GoldWorks.MODID, "block_tooltip");
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            switch (data.getString("Machine")) {
                case "injector" -> appendInjector(tooltip, data);
                case "embryo" -> appendEmbryo(tooltip, data);
                case "spring" -> appendSpring(tooltip, data);
                case "diffuser" -> appendDiffuser(tooltip, data);
                case "bookshelf" -> appendBookshelf(tooltip, data);
                case "generator" -> appendGenerator(tooltip, data);
                case "melter", "mint" -> appendMelterMint(tooltip, data);
                case "furnace" -> appendFurnace(tooltip, data);
                case "crusher", "catalyzer", "restorer" -> appendEnergyMachine(tooltip, data);
                case "solidifier" -> appendSolidifier(tooltip, data);
                case "pedestal" -> appendPedestal(tooltip, data);
                case "emitter" -> appendEmitter(tooltip, data);
                case "relay" -> appendRelay(tooltip, data);
                case "relay_multi" -> appendRelayMulti(tooltip, data);
                case "tank" -> appendTank(tooltip, data);
                case "vault" -> appendVault(tooltip, data);
                case "drawer" -> appendDrawer(tooltip, data);
                default -> {
                }
            }
        }

        private void appendInjector(ITooltip tooltip, CompoundTag data) {
            if (!data.contains("Bound")) {
                tooltip.add(Component.literal("§c未绑定台座（用灵能权杖右键绑定）"));
                return;
            }
            BlockPos bound = BlockPos.of(data.getLong("Bound"));
            tooltip.add(Component.literal(String.format("§a已绑定台座 §7(%d, %d, %d)",
                    bound.getX(), bound.getY(), bound.getZ())));
            int cooldown = data.getInt("Cooldown");
            int interval = data.getInt("Interval");
            tooltip.add(Component.literal("§7转化进度 §f" + progressBar(cooldown, interval)
                    + " §7" + (cooldown * 100 / Math.max(1, interval)) + "%"));
            if (data.getBoolean("Convertible")) {
                tooltip.add(Component.literal("§a转化条件：已满足"));
            } else {
                tooltip.add(Component.literal("§c转化条件：未满足（需九格同种矿石或九格充盈灵脉）"));
            }
        }

        private void appendEmbryo(ITooltip tooltip, CompoundTag data) {
            int progress = data.getInt("Progress");
            int total = Math.max(1, data.getInt("Total"));
            String source = data.getString("Source");
            if (!source.isEmpty()) {
                tooltip.add(Component.literal("§7源方块 §f" + source));
            }
            tooltip.add(Component.literal("§7演化进度 §f" + progressBar(progress, total)
                    + " §7" + (progress * 100 / total) + "%（需扩散核心覆盖）"));
        }

        private void appendSpring(ITooltip tooltip, CompoundTag data) {
            String source = data.getString("Source");
            if (source.isEmpty()) {
                tooltip.add(Component.literal("§c未记录源矿（旧版本放置或创造获取）"));
            } else if (data.getBoolean("IsVein")) {
                int ab = data.getInt("Abundance");
                String grade = ab == 2 ? "充盈" : ab == 1 ? "普通" : "贫瘠";
                tooltip.add(Component.literal("§b源矿：灵脉（" + grade + "）"));
            } else {
                tooltip.add(Component.literal("§b源矿：§f"
                        + com.psionics.item.SpiritSpringBlockItem.describeSource(source)));
            }
            tooltip.add(Component.literal("§7采集井核心压在其上即可持续出矿"));
        }

        private void appendDiffuser(ITooltip tooltip, CompoundTag data) {
            int dust = data.getInt("Dust");
            int capacity = Math.max(1, data.getInt("Capacity"));
            tooltip.add(Component.literal("§7灵能粉 §f" + dust + "§7/§f" + capacity
                    + (dust > 0 ? " §a工作中" : " §c已停止（放入灵能粉）")));
        }

        private void appendBookshelf(ITooltip tooltip, CompoundTag data) {
            int preset = data.getInt("Preset");
            String name = preset < SpiritBookshelfBlockEntity.PRESETS.length
                    ? SpiritBookshelfBlockEntity.PRESETS[preset].name() : "?";
            int energy = data.getInt("Energy");
            int capacity = Math.max(1, data.getInt("Capacity"));
            tooltip.add(Component.literal("§7预设 §f" + name
                    + (energy <= 0 && preset != 0 ? " §c（灵能耗尽，暂以均衡档生效）" : "")));
            tooltip.add(Component.literal("§7灵能 §f" + energy + "§7/§f" + capacity
                    + (energy > 0 ? "" : " §c（灵能球命中充能）")));
        }

        private void appendGenerator(ITooltip tooltip, CompoundTag data) {
            int energy = data.getInt("Energy");
            int capacity = Math.max(1, data.getInt("Capacity"));
            tooltip.add(Component.literal("§7存电 §f" + energy + "§7/§f" + capacity + " §7FE"));
            tooltip.add(Component.literal("§7" + progressBar(energy, capacity)
                    + " §7" + (energy * 100 / capacity) + "%"));
        }

        /** 熔币机 / 铸币机：进度 + 存电 + 液体 */
        private void appendMelterMint(ITooltip tooltip, CompoundTag data) {
            appendProgress(tooltip, data);
            appendEnergyLine(tooltip, data);
            appendFluidLine(tooltip, data);
        }

        private void appendFurnace(ITooltip tooltip, CompoundTag data) {
            appendProgress(tooltip, data);
            int burn = data.getInt("Burn");
            int burnTotal = Math.max(1, data.getInt("BurnTotal"));
            if (burn > 0) {
                tooltip.add(Component.literal("§7燃烧剩余 §f" + burn + "§7/§f" + burnTotal + " §7tick"));
            } else {
                tooltip.add(Component.literal("§c未燃烧（放入钱币作燃料）"));
            }
        }

        /** 粉碎机 / 催化机 / 还原机：进度 + 存电 */
        private void appendEnergyMachine(ITooltip tooltip, CompoundTag data) {
            appendProgress(tooltip, data);
            appendEnergyLine(tooltip, data);
        }

        private void appendSolidifier(ITooltip tooltip, CompoundTag data) {
            appendProgress(tooltip, data);
            appendEnergyLine(tooltip, data);
            appendFluidLine(tooltip, data);
        }

        private void appendPedestal(ITooltip tooltip, CompoundTag data) {
            tooltip.add(Component.literal("§7充能模式 §f" + (data.getBoolean("Boost") ? "§a开启" : "§c关闭")));
            if (data.contains("SlateName")) {
                tooltip.add(Component.literal("§7石板 §f" + data.getString("SlateName")
                        + " §7灵能 §f" + data.getInt("SlateCharge")
                        + "§7/§f" + SpiritPedestalBlockEntity.SLATE_CAPACITY));
            } else {
                tooltip.add(Component.literal("§c未放石板"));
            }
            // 展示物：名称 + 能量信息（图腾灵魂/灵能/魔力/FE 等）
            if (data.contains("DisplayName")) {
                String line = "§7展示物 §f" + data.getString("DisplayName");
                if (data.contains("ItemEnergy")) {
                    line += " §7（" + data.getString("ItemEnergy") + "）";
                }
                tooltip.add(Component.literal(line));
            }
            tooltip.add(Component.literal("§7环境灵能 §f" + data.getInt("Ambient")));
        }

        private void appendEmitter(ITooltip tooltip, CompoundTag data) {
            int energy = data.getInt("Energy");
            int capacity = Math.max(1, data.getInt("Capacity"));
            boolean blood = data.getBoolean("BloodTint");
            tooltip.add(Component.literal((blood ? "§4血灵能 §f" : "§7灵能 §f") + energy + "§7/§f" + capacity));
            String round = data.getString("Round");
            tooltip.add(Component.literal("§7弹药 §f" + (round.isEmpty() ? "§c空" : round)));
            int amps = data.getInt("Amplifiers");
            if (amps > 0) {
                tooltip.add(Component.literal("§7增幅水晶 §f×" + amps));
            }
            long bound = data.getLong("Bound");
            if (bound < 0) {
                tooltip.add(Component.literal("§c未绑定目标（权杖瞄准后绑定）"));
            } else {
                BlockPos p = BlockPos.of(bound);
                tooltip.add(Component.literal(String.format("§7绑定目标 §7(%d, %d, %d)",
                        p.getX(), p.getY(), p.getZ())));
            }
        }

        private void appendRelay(ITooltip tooltip, CompoundTag data) {
            long bound = data.getLong("Bound");
            if (bound < 0) {
                tooltip.add(Component.literal("§c未绑定目标（权杖瞄准后绑定）"));
            } else {
                BlockPos p = BlockPos.of(bound);
                tooltip.add(Component.literal(String.format("§7绑定目标 §7(%d, %d, %d)",
                        p.getX(), p.getY(), p.getZ())));
            }
        }

        private void appendRelayMulti(ITooltip tooltip, CompoundTag data) {
            int count = data.getInt("TargetCount");
            int max = Math.max(1, data.getInt("MaxTargets"));
            if (count <= 0) {
                tooltip.add(Component.literal("§c未绑定目标（权杖可绑最多 " + max + " 个）"));
            } else {
                tooltip.add(Component.literal("§7多相目标 §f" + count + "§7/§f" + max));
                for (int i = 0; i < count; i++) {
                    BlockPos p = BlockPos.of(data.getLong("Target" + i));
                    tooltip.add(Component.literal(String.format("  §7目标%d §7(%d, %d, %d)",
                            i + 1, p.getX(), p.getY(), p.getZ())));
                }
            }
        }

        private void appendTank(ITooltip tooltip, CompoundTag data) {
            String fluid = data.getString("Fluid");
            int amt = data.getInt("FluidAmt");
            int cap = Math.max(1, data.getInt("FluidCap"));
            tooltip.add(Component.literal(fluid.isEmpty() ? "§c空罐" : "§7液体 §f" + fluid));
            tooltip.add(Component.literal("§7存量 §f" + amt + "§7/§f" + cap + " §7mB"));
        }

        private void appendVault(ITooltip tooltip, CompoundTag data) {
            tooltip.add(Component.literal("§7已用 §f" + data.getInt("Used") + "§7/§f" + data.getInt("Slots") + " §7格"));
            tooltip.add(Component.literal("§7共存 §f" + data.getInt("Total") + " §7个物品"));
        }

        private void appendDrawer(ITooltip tooltip, CompoundTag data) {
            String item = data.getString("Item");
            tooltip.add(Component.literal(item.isEmpty() ? "§c空抽屉"
                    : "§7存放 §f" + item + " §7×" + data.getInt("Count")));
        }

        private void appendProgress(ITooltip tooltip, CompoundTag data) {
            int progress = data.getInt("Progress");
            int total = Math.max(1, data.getInt("Total"));
            tooltip.add(Component.literal("§7工作进度 §f" + progressBar(progress, total)
                    + " §7" + (progress * 100 / total) + "%"));
        }

        private void appendEnergyLine(ITooltip tooltip, CompoundTag data) {
            if (!data.contains("Energy")) return;
            int energy = data.getInt("Energy");
            int capacity = Math.max(1, data.getInt("Capacity"));
            tooltip.add(Component.literal("§7存电 §f" + energy + "§7/§f" + capacity + " §7FE"));
        }

        private void appendFluidLine(ITooltip tooltip, CompoundTag data) {
            if (!data.contains("FluidAmt")) return;
            String fluid = data.getString("Fluid");
            int amt = data.getInt("FluidAmt");
            int cap = Math.max(1, data.getInt("FluidCap"));
            tooltip.add(Component.literal(fluid.isEmpty() ? "§c无液体" : "§7液体 §f" + fluid
                    + " §f" + amt + "§7/§f" + cap + " §7mB"));
        }

        /** 十格进度条 */
        private String progressBar(int value, int total) {
            int filled = Math.round(value * 10.0f / Math.max(1, total));
            filled = Math.max(0, Math.min(10, filled));
            return "§a" + "■".repeat(filled) + "§8" + "□".repeat(10 - filled) + "§f";
        }
    }
}

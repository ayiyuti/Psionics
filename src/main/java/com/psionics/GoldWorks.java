package com.psionics;

import com.psionics.block.GoldCoinGeneratorBlock;
import com.psionics.block.GoldCoinMelterBlock;
import com.psionics.block.GoldCoinMintBlock;
import com.psionics.block.GoldDrawerBlock;
import com.psionics.block.GoldFurnaceBlock;
import com.psionics.block.GoldFluidPipeBlock;
import com.psionics.block.GoldFluidTankBlock;
import com.psionics.block.GoldItemPipeBlock;
import com.psionics.block.GoldPipeBoosterBlock;
import com.psionics.block.GoldPipeFilterBlock;
import com.psionics.block.GoldPipeItemBoosterBlock;
import com.psionics.block.GoldPipeItemFilterBlock;
import com.psionics.block.GoldPipeValveBlock;
import com.psionics.block.GoldVaultBlock;
import com.psionics.block.SpiritVeinBlock;
import com.psionics.block.SpiritHarvesterCoreBlock;
import com.psionics.block.MachineFrameBlock;
import com.psionics.blockentity.SpiritHarvesterBlockEntity;
import com.psionics.blockentity.MachineFrameBlockEntity;
import com.psionics.blockentity.GoldCoinGeneratorBlockEntity;
import com.psionics.blockentity.GoldCoinMelterBlockEntity;
import com.psionics.blockentity.GoldCoinMintBlockEntity;
import com.psionics.blockentity.GoldDrawerBlockEntity;
import com.psionics.blockentity.GoldFurnaceBlockEntity;
import com.psionics.blockentity.GoldFluidPipeBlockEntity;
import com.psionics.blockentity.GoldFluidTankBlockEntity;
import com.psionics.blockentity.GoldItemPipeBlockEntity;
import com.psionics.blockentity.GoldVaultBlockEntity;
import com.psionics.blockentity.GoldPipeBoosterBlockEntity;
import com.psionics.blockentity.GoldPipeFilterBlockEntity;
import com.psionics.blockentity.GoldPipeItemBoosterBlockEntity;
import com.psionics.blockentity.GoldPipeItemFilterBlockEntity;
import com.psionics.blockentity.GoldPipeValveBlockEntity;
import com.psionics.blockentity.SpiritCrusherBlockEntity;
import com.psionics.blockentity.SpiritSolidifierBlockEntity;
import com.psionics.fluid.MoltenCoinFluidType;
import com.psionics.item.FortuneTalismanItem;
import com.psionics.item.PovertyRingItem;
import com.psionics.item.SpiritPendantItem;
import com.psionics.item.WrenchItem;
import com.psionics.menu.GoldCoinGeneratorMenu;
import com.psionics.menu.GoldCoinMelterMenu;
import com.psionics.menu.GoldCoinMintMenu;
import com.psionics.menu.GoldFurnaceMenu;
import com.psionics.menu.GoldFluidTankMenu;
import com.psionics.menu.SpiritHarvesterMenu;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;

@Mod(GoldWorks.MODID)
public class GoldWorks {
    public static final String MODID = "goldworks";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, MODID);
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MODID);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MODID);
    // 交界维度：自定义区块生成器与群系分配
    public static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, MODID);
    public static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MODID);

    public static final RegistryObject<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> BOUNDARY_CHUNK_GEN =
            CHUNK_GENERATORS.register("boundary", () -> com.psionics.world.BoundaryChunkGenerator.CODEC);
    public static final RegistryObject<com.mojang.serialization.Codec<? extends net.minecraft.world.level.biome.BiomeSource>> BOUNDARY_BIOME_SOURCE =
            BIOME_SOURCES.register("boundary", () -> com.psionics.world.BoundaryBiomeSource.CODEC);
    public static final RegistryObject<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> DUNGEON_CHUNK_GENERATOR =
            CHUNK_GENERATORS.register("dungeon", () -> com.psionics.world.DungeonChunkGenerator.CODEC);

    /** 血的诅咒：使用血灵能后缠上玩家，喝牛奶解不掉 */
    public static final RegistryObject<net.minecraft.world.effect.MobEffect> BLOOD_CURSE =
            MOB_EFFECTS.register("blood_curse", com.psionics.spirit.BloodCurseEffect::new);

    /** 血灵狂化：血灵之森对 Goety 仆从的专属加成，全属性翻倍（时长在群系内持续刷新） */
    public static final RegistryObject<net.minecraft.world.effect.MobEffect> BLOOD_FRENZY =
            MOB_EFFECTS.register("blood_frenzy", com.psionics.spirit.BloodFrenzyEffect::new);


    // ===== 神化（Apotheosis）联动：可选前置 =====
    // 书架类直接实现了神化的接口，没装神化时加载该类会 NoClassDefFoundError，
    // 所以书架的方块/物品/方块实体走独立注册器：没装神化就整套不注册，物品直接不存在。
    public static final boolean HAS_APOTHEOSIS = net.minecraftforge.fml.ModList.get().isLoaded("apotheosis");
    // 诡厄巫法联动：没装时灵能方舟整套不存在
    public static final boolean HAS_GOETY = net.minecraftforge.fml.ModList.get().isLoaded("goety");
    // 铁魔法（Iron's Spells 'n Spellbooks）联动：没装时灵能魔药不注册
    public static final boolean HAS_IRONS_SPELLBOOKS = net.minecraftforge.fml.ModList.get().isLoaded("irons_spellbooks");
    public static final DeferredRegister<Item> IRONS_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<Block> GOETY_BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> GOETY_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> GOETY_BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<Block> APOTHEOSIS_BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> APOTHEOSIS_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> APOTHEOSIS_BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);

    // ===== 钱币标签：机器认所有打上这个标签的物品当钱用 =====
    // 标签内容在 data/goldworks/tags/items/coins.json，里面已包含 forge:coins 和 c:coins 两个公共钱币标签
    public static final TagKey<Item> COINS_TAG = TagKey.create(Registries.ITEM,
            new ResourceLocation(MODID, "coins"));

    // ===== 方块与物品（如果你的项目里已经注册过，请看 README 的 A 情况）=====
    public static final RegistryObject<Block> GOLD_COIN_GENERATOR = BLOCKS.register("gold_coin_generator",
            () -> new GoldCoinGeneratorBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> GOLD_FURNACE = BLOCKS.register("gold_furnace",
            () -> new GoldFurnaceBlock(BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> GOLD_COIN_MELTER = BLOCKS.register("gold_coin_melter",
            () -> new GoldCoinMelterBlock(BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> GOLD_COIN_MINT = BLOCKS.register("gold_coin_mint",
            () -> new GoldCoinMintBlock(BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> FLUID_TANK = BLOCKS.register("fluid_tank",
            () -> new GoldFluidTankBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> FLUID_PIPE = BLOCKS.register("fluid_pipe",
            () -> new GoldFluidPipeBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> PIPE_VALVE = BLOCKS.register("pipe_valve",
            () -> new GoldPipeValveBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> PIPE_FILTER = BLOCKS.register("pipe_filter",
            () -> new GoldPipeFilterBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> PIPE_BOOSTER = BLOCKS.register("pipe_booster",
            () -> new GoldPipeBoosterBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> ITEM_PIPE = BLOCKS.register("item_pipe",
            () -> new GoldItemPipeBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> PIPE_ITEM_FILTER = BLOCKS.register("pipe_item_filter",
            () -> new GoldPipeItemFilterBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    public static final RegistryObject<Block> PIPE_ITEM_BOOSTER = BLOCKS.register("pipe_item_booster",
            () -> new GoldPipeItemBoosterBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion().forceSolidOn()));
    // 金库：54 格大容量存储，带界面，管道可对接
    public static final RegistryObject<Block> GOLD_VAULT = BLOCKS.register("gold_vault",
            () -> new GoldVaultBlock(BlockBehaviour.Properties.of().strength(3.0F, 6.0F).sound(SoundType.METAL)));
    // 存储抽屉：单物品 4096 个，正面显示存量
    public static final RegistryObject<Block> STORAGE_DRAWER = BLOCKS.register("storage_drawer",
            () -> new GoldDrawerBlock(BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD)));
    // 灵脉：自然生成在深板岩层的灵能金矿，丰度影响原石产量
    public static final RegistryObject<Block> SPIRIT_VEIN = BLOCKS.register("spirit_vein",
            () -> new SpiritVeinBlock(BlockBehaviour.Properties.of().strength(3.5F, 6.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    // 通用多方块基座：铺在多方块结构底层，核心成型后隐形、由核心大模型整体渲染
    public static final RegistryObject<Block> MACHINE_FRAME = BLOCKS.register("machine_frame",
            () -> new com.psionics.block.MachineFrameBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.STONE).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Block> HARVESTER_CORE = BLOCKS.register("spirit_harvester_core",
            () -> new com.psionics.block.SpiritHarvesterCoreBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    // 灵脉泉源：采集井核心压在其上时持续产出灵能金原石
    public static final RegistryObject<Block> SPIRIT_SOURCE = BLOCKS.register("spirit_source",
            () -> new com.psionics.block.SpiritSourceBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.STONE)));
    // 灵脉注入石板：半砖装置，权杖绑定台座后消耗石板灵能转化下方 3x3 原矿为涌泉原胚
    public static final RegistryObject<Block> SPIRIT_INJECTOR = BLOCKS.register("spirit_injector",
            () -> new com.psionics.block.SpiritInjectorBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.STONE).forceSolidOn().noOcclusion()));
    // 涌泉原胚：注入产物，在扩散核心下方 3x3x1 范围内慢慢演化成涌泉；挖掉即消散
    public static final RegistryObject<Block> SPRING_EMBRYO = BLOCKS.register("spring_embryo",
            () -> new com.psionics.block.SpringEmbryoBlock(BlockBehaviour.Properties.of()
                    .strength(1.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 涌泉：原胚演化成品，暂时只能放采集井核心下采矿；产出跟源方块走（兼容其他模组矿石）
    public static final RegistryObject<Block> SPIRIT_SPRING = BLOCKS.register("spirit_spring",
            () -> new com.psionics.block.SpiritSpringBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 术式发射器：方块形态的术式炮台，六向 + 红石上升沿朝面对方向发射一次
    public static final RegistryObject<Block> SPELL_EMITTER = BLOCKS.register("spell_emitter",
            () -> new com.psionics.block.SpellEmitterBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 高级术式发射器：升级版，内置灵能上限 30000（基础版 10 倍），其余机制一致
    public static final RegistryObject<Block> SPELL_EMITTER_ADVANCED = BLOCKS.register("spell_emitter_advanced",
            () -> new com.psionics.block.SpellEmitterBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 术式中继器：接住发射器光束后朝绑定目标（或自身朝向）续射，可链式串联
    public static final RegistryObject<Block> SPELL_RELAY = BLOCKS.register("spell_relay",
            () -> new com.psionics.block.SpellRelayBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 多相中继器：单相中继器的多目标版——最多绑 3 个目标，光束同时朝每个目标续射
    public static final RegistryObject<Block> SPELL_RELAY_MULTI = BLOCKS.register("spell_relay_multi",
            () -> new com.psionics.block.SpellRelayMultiBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    // 灵能扩散核心：塞灵能粉缓慢提升周围 24 格含灵能量，无界面右键放入取出
    // noOcclusion：模型是镂空框架不是整块，不关遮挡会把相邻方块的面剔掉（透视地板）
    public static final RegistryObject<Block> SPIRIT_DIFFUSER = BLOCKS.register("spirit_diffuser_core",
            () -> new com.psionics.block.SpiritDiffuserBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).noOcclusion()));
    // 灵能粉碎机两档：基础 1 原石出 1 粉；高能 2 纯净原石出 5 粉（2.5 倍）
    public static final RegistryObject<Block> SPIRIT_CRUSHER = BLOCKS.register("spirit_crusher",
            () -> new com.psionics.block.SpiritCrusherBlock(com.psionics.block.SpiritCrusherBlock.Tier.BASIC,
                    BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> SPIRIT_CRUSHER_ADVANCED = BLOCKS.register("spirit_crusher_advanced",
            () -> new com.psionics.block.SpiritCrusherBlock(com.psionics.block.SpiritCrusherBlock.Tier.ADVANCED,
                    BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.STONE)));
    // 灵能催化机：2 原石 + 催化剂 → 2 纯净灵能金原石（替代原催化粉碎机）
    public static final RegistryObject<Block> SPIRIT_CATALYZER = BLOCKS.register("spirit_catalyzer",
            () -> new com.psionics.block.SpiritCatalyzerBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.STONE)));
    // 灵能还原机：2 灵能粉 → 1 灵能金原石（粉碎的逆过程）
    public static final RegistryObject<Block> SPIRIT_RESTORER = BLOCKS.register("spirit_restorer",
            () -> new com.psionics.block.SpiritRestorerBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.STONE)));
    // 灵能固化机：1000 mB 熔融灵能液 + 电 → 5 个灵能催化剂
    public static final RegistryObject<Block> SPIRIT_SOLIDIFIER = BLOCKS.register("spirit_solidifier",
            () -> new com.psionics.block.SpiritSolidifierBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.STONE)));
    // 灵能台座：放灵能石板充能；红石信号或灵能权杖开启充能模式抬升环境灵气
    public static final RegistryObject<Block> SPIRIT_PEDESTAL = BLOCKS.register("spirit_pedestal",
            () -> new com.psionics.block.SpiritPedestalBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.STONE)));
    // 灵能汇聚器：带灵能球属性的术式打中它，把灵能按 1:10 转成相邻魔法模组装置的能量
    public static final RegistryObject<Block> SPIRIT_AGGREGATOR = BLOCKS.register("spirit_aggregator",
            () -> new com.psionics.block.SpiritAggregatorBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Item> SPIRIT_AGGREGATOR_ITEM = ITEMS.register("spirit_aggregator",
            () -> new BlockItem(SPIRIT_AGGREGATOR.get(), new Item.Properties()));
    // 精魄复制阵：放入精魄模板，灵能球术式弹命中充能，攒满复制出相同精魄；灵灾期间充能翻倍
    public static final RegistryObject<Block> ESSENCE_COPIER = BLOCKS.register("essence_copier",
            () -> new com.psionics.block.EssenceCopierBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Item> ESSENCE_COPIER_ITEM = ITEMS.register("essence_copier",
            () -> new BlockItem(ESSENCE_COPIER.get(), new Item.Properties()));
    // 药剂灌注器：玻璃瓶 + 灵能 → 灵能魔药，模组内量产灵能魔药（没装铁魔法时只充能不出药）
    public static final RegistryObject<Block> POTION_INFUSER = BLOCKS.register("potion_infuser",
            () -> new com.psionics.block.PotionInfuserBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Item> POTION_INFUSER_ITEM = ITEMS.register("potion_infuser",
            () -> new BlockItem(POTION_INFUSER.get(), new Item.Properties()));
    // 精魄：灵系生物死后留下的灵之结晶，NBT 记生物种类，复制阵的复制模板
    public static final RegistryObject<Item> SPIRIT_ESSENCE = ITEMS.register("spirit_essence",
            () -> new com.psionics.item.SpiritEssenceItem(new Item.Properties().stacksTo(16)));
    // 灵灾精魄：灵灾期间刷出的灵系怪必掉，高级合成（灵能信标/精魄弹匣）的关键材料
    public static final RegistryObject<Item> CALAMITY_ESSENCE = ITEMS.register("calamity_essence",
            () -> new Item(new Item.Properties().stacksTo(16)));
    // 精魄弹匣：装进灵能枪，接下来 8 发术式弹伤害翻倍
    public static final RegistryObject<Item> ESSENCE_MAGAZINE = ITEMS.register("essence_magazine",
            () -> new com.psionics.item.EssenceMagazineItem(new Item.Properties().stacksTo(4)));
    // 灵能信标：放入精魄当燃料，给周围 16 格玩家持续回血+急迫
    public static final RegistryObject<Block> SPIRIT_BEACON = BLOCKS.register("spirit_beacon",
            () -> new com.psionics.block.SpiritBeaconBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Item> SPIRIT_BEACON_ITEM = ITEMS.register("spirit_beacon",
            () -> new BlockItem(SPIRIT_BEACON.get(), new Item.Properties()));
    // 灵能魔药：喝下恢复铁魔法魔力（仅装了铁魔法才注册，没装时物品不存在）
    public static final RegistryObject<Item> SPIRIT_MANA_POTION = IRONS_ITEMS.register("spirit_mana_potion",
            () -> new com.psionics.item.SpiritManaPotionItem(new Item.Properties().stacksTo(16)));
    // 灵能方舟：与诡厄巫法联动的灵魂方舟（便宜版），绑定拥有者、无复活功能，汇聚器/灵能球可充能
    // 没装诡厄时整套不注册，物品直接不存在
    public static final RegistryObject<Block> SPIRIT_ARCA = GOETY_BLOCKS.register("spirit_arca",
            () -> new com.psionics.block.SpiritArcaBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.AMETHYST).forceSolidOn().noOcclusion()));
    public static final RegistryObject<Item> SPIRIT_ARCA_ITEM = GOETY_ITEMS.register("spirit_arca",
            () -> new BlockItem(SPIRIT_ARCA.get(), new Item.Properties()));
    // 灵能书架：消耗灵能切换神化（Apotheosis）附魔属性预设，放附魔台旁生效（仅装了神化才注册）
    public static final RegistryObject<Block> SPIRIT_BOOKSHELF = APOTHEOSIS_BLOCKS.register("spirit_bookshelf",
            () -> new com.psionics.block.SpiritBookshelfBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Item> SPIRIT_BOOKSHELF_ITEM = APOTHEOSIS_ITEMS.register("spirit_bookshelf",
            () -> new BlockItem(SPIRIT_BOOKSHELF.get(), new Item.Properties()));
    // 武器配置台：术士发射器改色/装弹/升级的工作台
    public static final RegistryObject<Block> WEAPON_CONFIG_TABLE = BLOCKS.register("weapon_config_table",
            () -> new com.psionics.block.WeaponConfigTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.STONE)));
    // 术法编辑台：空术式弹 + 术式核心 + 灵能粉 → 术式弹
    public static final RegistryObject<Block> SPELL_EDITING_TABLE = BLOCKS.register("spell_editing_table",
            () -> new com.psionics.block.SpellEditingTableBlock(BlockBehaviour.Properties.of()
                    .strength(3.5F).sound(SoundType.STONE)));
    // 升级模块：插进基座拐角插孔的物品，为核心提供被动加成（同种叠加，可随时取出）

    // 灵脉物品形态：创造栏三档纯度各占一格，放置后是对应档位
    public static final RegistryObject<Item> SPIRIT_VEIN_ITEM = ITEMS.register("spirit_vein",
            () -> new com.psionics.item.SpiritVeinBlockItem(SPIRIT_VEIN.get(), new Item.Properties()));

    public static final RegistryObject<Item> GOLD_COIN = ITEMS.register("gold_coin", () -> new Item(new Item.Properties()));

    // 地面粉末层：灵能粉 / 灰烬的放置形态（红石粉样式薄层）
    public static final RegistryObject<Block> SPIRIT_DUST_GROUND = BLOCKS.register("spirit_dust_ground",
            () -> new com.psionics.block.GroundDustBlock(BlockBehaviour.Properties.of()
                    .strength(0.05F).sound(SoundType.SNOW).noCollission().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), false, 8));
    public static final RegistryObject<Block> ASH_GROUND = BLOCKS.register("ash_ground",
            () -> new com.psionics.block.GroundDustBlock(BlockBehaviour.Properties.of()
                    .strength(0.05F).sound(SoundType.SNOW).noCollission().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), true, 8));
    // 速燃灰烬引信：红橙色，每格 0.1 秒烧完，火头飞快
    public static final RegistryObject<Block> ASH_GROUND_FAST = BLOCKS.register("ash_ground_fast",
            () -> new com.psionics.block.GroundDustBlock(BlockBehaviour.Properties.of()
                    .strength(0.05F).sound(SoundType.SNOW).noCollission().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), true, 2));
    // 缓燃灰烬引信：暗蓝紫色，每格 1.5 秒烧完，适合长延时
    public static final RegistryObject<Block> ASH_GROUND_SLOW = BLOCKS.register("ash_ground_slow",
            () -> new com.psionics.block.GroundDustBlock(BlockBehaviour.Properties.of()
                    .strength(0.05F).sound(SoundType.SNOW).noCollission().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), true, 30));
    // 灵能聚合台：魔法线专属工作台，无界面，从附近灵能台座抽取材料聚合
    public static final RegistryObject<Block> SPIRIT_AGGREGATION_TABLE = BLOCKS.register("spirit_aggregation_table",
            () -> new com.psionics.block.SpiritAggregationTableBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F).sound(SoundType.DEEPSLATE_TILES).requiresCorrectToolForDrops()));

    // ===== 建筑装饰方块（灵能工艺视觉语言：深色石 + 金纹 + 蓝青晶体） =====
    public static final RegistryObject<Block> SPIRIT_STONE = BLOCKS.register("spirit_stone",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_STONE_BRICKS = BLOCKS.register("spirit_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHISELED_SPIRIT_STONE = BLOCKS.register("chiseled_spirit_stone",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_PILLAR = BLOCKS.register("spirit_pillar",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_GOLD_BLOCK = BLOCKS.register("spirit_gold_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(3.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_CRYSTAL_BLOCK = BLOCKS.register("spirit_crystal_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F, 4.0F)
                    .sound(SoundType.AMETHYST).lightLevel(s -> 7)));
    public static final RegistryObject<Block> SPIRIT_LAMP = BLOCKS.register("spirit_lamp",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F, 4.0F)
                    .sound(SoundType.AMETHYST).lightLevel(s -> 15)));
    public static final RegistryObject<Block> SPIRIT_STONE_STAIRS = BLOCKS.register("spirit_stone_stairs",
            () -> new StairBlock(SPIRIT_STONE.get().defaultBlockState(), BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_STONE_SLAB = BLOCKS.register("spirit_stone_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_STONE_BRICK_STAIRS = BLOCKS.register("spirit_stone_brick_stairs",
            () -> new StairBlock(SPIRIT_STONE_BRICKS.get().defaultBlockState(), BlockBehaviour.Properties.of()
                    .strength(2.0F, 6.0F).sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SPIRIT_STONE_BRICK_SLAB = BLOCKS.register("spirit_stone_brick_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops()));

    // ===== 生灵木套装（生灵之地 / 血灵之森群系树木） =====
    public static final RegistryObject<Block> SPIRIT_LOG_STRIPPED = BLOCKS.register("spirit_log_stripped",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().strength(2.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> SPIRIT_LOG = BLOCKS.register("spirit_log",
            () -> new com.psionics.block.WoodLogBlock(BlockBehaviour.Properties.of().strength(2.0F)
                    .sound(SoundType.WOOD), SPIRIT_LOG_STRIPPED));
    public static final RegistryObject<Block> SPIRIT_LEAVES = BLOCKS.register("spirit_leaves",
            () -> new LeavesBlock(BlockBehaviour.Properties.of().strength(0.2F)
                    .randomTicks().sound(SoundType.GRASS).noOcclusion()
                    .lightLevel(s -> 3)));
    public static final RegistryObject<Block> SPIRIT_SAPLING = BLOCKS.register("spirit_sapling",
            () -> new SaplingBlock(new com.psionics.block.GoldTreeGrower("spirit_tree"),
                    BlockBehaviour.Properties.of().noCollission().instabreak()
                            .sound(SoundType.GRASS).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> SPIRIT_PLANKS = BLOCKS.register("spirit_planks",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    // 生灵框架：实心框架方块（聚合台产物），微光
    public static final RegistryObject<Block> SPIRIT_FRAME = BLOCKS.register("spirit_frame",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(s -> 3)));
    // 生灵框架核心：摆进门框空缺，用生灵之心右键激活成传送门
    public static final RegistryObject<Block> SPIRIT_FRAME_CORE = BLOCKS.register("spirit_frame_core",
            () -> new com.psionics.block.FrameCoreBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                            .sound(SoundType.WOOD).lightLevel(s -> 7),
                    SPIRIT_FRAME, GoldWorks.SPIRIT_HEART, GoldWorks.SPIRIT_PORTAL, "spirit"));
    // 生灵传送门：进入后传送到生灵之地维度；交界维度内镜面回程门为血灵门
    public static final RegistryObject<Block> SPIRIT_PORTAL = BLOCKS.register("spirit_portal",
            () -> new com.psionics.block.SpiritPortalBlock(BlockBehaviour.Properties.of()
                            .noCollission().instabreak().sound(SoundType.GLASS)
                            .lightLevel(s -> 11).noLootTable(),
                    new net.minecraft.resources.ResourceLocation("goldworks", "spirit_land_dim"),
                    SPIRIT_FRAME, 4.0, GoldWorks.BLOOD_PORTAL));
    public static final RegistryObject<Block> SPIRIT_STAIRS = BLOCKS.register("spirit_stairs",
            () -> new StairBlock(SPIRIT_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.of()
                    .strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> SPIRIT_SLAB = BLOCKS.register("spirit_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> SPIRIT_FENCE = BLOCKS.register("spirit_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> SPIRIT_FENCE_GATE = BLOCKS.register("spirit_fence_gate",
            () -> new FenceGateBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), WoodType.OAK));
    public static final RegistryObject<Block> SPIRIT_DOOR = BLOCKS.register("spirit_door",
            () -> new DoorBlock(BlockBehaviour.Properties.of().strength(3.0F)
                    .sound(SoundType.WOOD).noOcclusion(), BlockSetType.OAK));
    public static final RegistryObject<Block> SPIRIT_TRAPDOOR = BLOCKS.register("spirit_trapdoor",
            () -> new TrapDoorBlock(BlockBehaviour.Properties.of().strength(3.0F)
                    .sound(SoundType.WOOD).noOcclusion(), BlockSetType.OAK));
    public static final RegistryObject<Block> SPIRIT_PRESSURE_PLATE = BLOCKS.register("spirit_pressure_plate",
            () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, BlockBehaviour.Properties.of()
                    .strength(1.5F).sound(SoundType.WOOD), BlockSetType.OAK));
    public static final RegistryObject<Block> SPIRIT_BUTTON = BLOCKS.register("spirit_button",
            () -> new ButtonBlock(BlockBehaviour.Properties.of().noCollission().strength(0.5F)
                    .sound(SoundType.WOOD), BlockSetType.OAK, 20, true));

    // ===== 血灵木套装（血灵之森群系树木） =====
    public static final RegistryObject<Block> BLOOD_LOG_STRIPPED = BLOCKS.register("blood_log_stripped",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().strength(2.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> BLOOD_LOG = BLOCKS.register("blood_log",
            () -> new com.psionics.block.WoodLogBlock(BlockBehaviour.Properties.of().strength(2.0F)
                    .sound(SoundType.WOOD), BLOOD_LOG_STRIPPED));
    public static final RegistryObject<Block> BLOOD_LEAVES = BLOCKS.register("blood_leaves",
            () -> new LeavesBlock(BlockBehaviour.Properties.of().strength(0.2F)
                    .randomTicks().sound(SoundType.GRASS).noOcclusion()));
    public static final RegistryObject<Block> BLOOD_SAPLING = BLOCKS.register("blood_sapling",
            () -> new SaplingBlock(new com.psionics.block.GoldTreeGrower("blood_tree"),
                    BlockBehaviour.Properties.of().noCollission().instabreak()
                            .sound(SoundType.GRASS).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> BLOOD_PLANKS = BLOCKS.register("blood_planks",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    // 血灵框架：实心框架方块（聚合台产物），微光
    public static final RegistryObject<Block> BLOOD_FRAME = BLOCKS.register("blood_frame",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(s -> 3)));
    // 血灵框架核心：摆进门框空缺，用血灵之心右键激活成传送门
    public static final RegistryObject<Block> BLOOD_FRAME_CORE = BLOCKS.register("blood_frame_core",
            () -> new com.psionics.block.FrameCoreBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                            .sound(SoundType.WOOD).lightLevel(s -> 7),
                    BLOOD_FRAME, GoldWorks.BLOOD_HEART, GoldWorks.BLOOD_PORTAL, "blood"));
    // 血灵传送门：进入后传送到血灵之森维度；交界维度内镜面回程门为生灵门
    public static final RegistryObject<Block> BLOOD_PORTAL = BLOCKS.register("blood_portal",
            () -> new com.psionics.block.SpiritPortalBlock(BlockBehaviour.Properties.of()
                            .noCollission().instabreak().sound(SoundType.GLASS)
                            .lightLevel(s -> 11).noLootTable(),
                    new net.minecraft.resources.ResourceLocation("goldworks", "blood_forest_dim"),
                    BLOOD_FRAME, 32.0, GoldWorks.SPIRIT_PORTAL));
    // ===== 交界系列（生灵与血灵的交界，功能后续迭代） =====
    // 交界框架：紫色实心框架方块（聚合台产物），微光
    public static final RegistryObject<Block> BOUNDARY_FRAME = BLOCKS.register("boundary_frame",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .lightLevel(s -> 3)));
    // 交界框架核心：摆进门框空缺，用交界之星右键激活成交界传送门
    public static final RegistryObject<Block> BOUNDARY_FRAME_CORE = BLOCKS.register("boundary_frame_core",
            () -> new com.psionics.block.FrameCoreBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                            .sound(SoundType.WOOD).lightLevel(s -> 7),
                    BOUNDARY_FRAME, GoldWorks.BOUNDARY_STAR, GoldWorks.BOUNDARY_PORTAL, "boundary"));
    // 交界传送门：主世界走进去 → 交界维度（落点固定在 0,0 长廊顶面）；交界维度走进去 → 回主世界
    public static final RegistryObject<Block> BOUNDARY_PORTAL = BLOCKS.register("boundary_portal",
            () -> new com.psionics.block.BoundaryPortalBlock(BlockBehaviour.Properties.of()
                            .noCollission().instabreak().sound(SoundType.GLASS)
                            .lightLevel(s -> 11).noLootTable(),
                    BOUNDARY_FRAME));
    // ===== 地下城系列 =====
    // 地城之门：竖井底部与地下城入口大厅的传送踏板，踩上去触发
    public static final RegistryObject<Block> DUNGEON_GATE = BLOCKS.register("dungeon_gate",
            () -> new com.psionics.block.DungeonGateBlock(BlockBehaviour.Properties.of()
                    .noCollission().strength(1.5F).sound(SoundType.STONE)
                    .lightLevel(s -> 7)));
    // 下层祭坛：上层大厅里的付费机关，投 8 枚金币传送到同一单元下层
    public static final RegistryObject<Block> DUNGEON_ALTAR = BLOCKS.register("dungeon_altar",
            () -> new com.psionics.block.DungeonAltarBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.DEEPSLATE)
                    .lightLevel(s -> 7)));
    // 下层传送阵：上下层互访的免费入口（替代旧穿层竖井），右键传送
    public static final RegistryObject<Block> DUNGEON_PAD = BLOCKS.register("dungeon_pad",
            () -> new com.psionics.block.DungeonPadBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F, 6.0F).sound(SoundType.STONE)
                    .lightLevel(s -> 9)));
    public static final RegistryObject<Block> BLOOD_STAIRS = BLOCKS.register("blood_stairs",
            () -> new StairBlock(BLOOD_PLANKS.get().defaultBlockState(), BlockBehaviour.Properties.of()
                    .strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> BLOOD_SLAB = BLOCKS.register("blood_slab",
            () -> new SlabBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> BLOOD_FENCE = BLOCKS.register("blood_fence",
            () -> new FenceBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)));
    public static final RegistryObject<Block> BLOOD_FENCE_GATE = BLOCKS.register("blood_fence_gate",
            () -> new FenceGateBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), WoodType.OAK));
    public static final RegistryObject<Block> BLOOD_DOOR = BLOCKS.register("blood_door",
            () -> new DoorBlock(BlockBehaviour.Properties.of().strength(3.0F)
                    .sound(SoundType.WOOD).noOcclusion(), BlockSetType.OAK));
    public static final RegistryObject<Block> BLOOD_TRAPDOOR = BLOCKS.register("blood_trapdoor",
            () -> new TrapDoorBlock(BlockBehaviour.Properties.of().strength(3.0F)
                    .sound(SoundType.WOOD).noOcclusion(), BlockSetType.OAK));
    public static final RegistryObject<Block> BLOOD_PRESSURE_PLATE = BLOCKS.register("blood_pressure_plate",
            () -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, BlockBehaviour.Properties.of()
                    .strength(1.5F).sound(SoundType.WOOD), BlockSetType.OAK));
    public static final RegistryObject<Block> BLOOD_BUTTON = BLOCKS.register("blood_button",
            () -> new ButtonBlock(BlockBehaviour.Properties.of().noCollission().strength(0.5F)
                    .sound(SoundType.WOOD), BlockSetType.OAK, 20, true));

    // 灰烬 / 灵能粉：物品形态同时是地面粉末层的放置物品（像红石粉一样能铺在地上）
    public static final RegistryObject<Item> ASH = ITEMS.register("ash",
            () -> new BlockItem(ASH_GROUND.get(), new Item.Properties()));
    // 速燃 / 缓燃引信的放置物品
    public static final RegistryObject<Item> ASH_FAST = ITEMS.register("ash_fast",
            () -> new BlockItem(ASH_GROUND_FAST.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASH_SLOW = ITEMS.register("ash_slow",
            () -> new BlockItem(ASH_GROUND_SLOW.get(), new Item.Properties()));
    // 灵能聚合台的放置物品
    public static final RegistryObject<Item> SPIRIT_AGGREGATION_TABLE_ITEM = ITEMS.register("spirit_aggregation_table",
            () -> new BlockItem(SPIRIT_AGGREGATION_TABLE.get(), new Item.Properties()));
    // ===== 建筑装饰方块物品 =====
    public static final RegistryObject<Item> SPIRIT_STONE_ITEM = ITEMS.register("spirit_stone",
            () -> new BlockItem(SPIRIT_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STONE_BRICKS_ITEM = ITEMS.register("spirit_stone_bricks",
            () -> new BlockItem(SPIRIT_STONE_BRICKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHISELED_SPIRIT_STONE_ITEM = ITEMS.register("chiseled_spirit_stone",
            () -> new BlockItem(CHISELED_SPIRIT_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_PILLAR_ITEM = ITEMS.register("spirit_pillar",
            () -> new BlockItem(SPIRIT_PILLAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_GOLD_BLOCK_ITEM = ITEMS.register("spirit_gold_block",
            () -> new BlockItem(SPIRIT_GOLD_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_CRYSTAL_BLOCK_ITEM = ITEMS.register("spirit_crystal_block",
            () -> new BlockItem(SPIRIT_CRYSTAL_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_LAMP_ITEM = ITEMS.register("spirit_lamp",
            () -> new BlockItem(SPIRIT_LAMP.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STONE_STAIRS_ITEM = ITEMS.register("spirit_stone_stairs",
            () -> new BlockItem(SPIRIT_STONE_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STONE_SLAB_ITEM = ITEMS.register("spirit_stone_slab",
            () -> new BlockItem(SPIRIT_STONE_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STONE_BRICK_STAIRS_ITEM = ITEMS.register("spirit_stone_brick_stairs",
            () -> new BlockItem(SPIRIT_STONE_BRICK_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STONE_BRICK_SLAB_ITEM = ITEMS.register("spirit_stone_brick_slab",
            () -> new BlockItem(SPIRIT_STONE_BRICK_SLAB.get(), new Item.Properties()));
    // ===== 生灵木套装物品 =====
    public static final RegistryObject<Item> SPIRIT_LOG_ITEM = ITEMS.register("spirit_log",
            () -> new BlockItem(SPIRIT_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_LOG_STRIPPED_ITEM = ITEMS.register("spirit_log_stripped",
            () -> new BlockItem(SPIRIT_LOG_STRIPPED.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_LEAVES_ITEM = ITEMS.register("spirit_leaves",
            () -> new BlockItem(SPIRIT_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_SAPLING_ITEM = ITEMS.register("spirit_sapling",
            () -> new BlockItem(SPIRIT_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_PLANKS_ITEM = ITEMS.register("spirit_planks",
            () -> new BlockItem(SPIRIT_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_FRAME_ITEM = ITEMS.register("spirit_frame",
            () -> new BlockItem(SPIRIT_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_FRAME_CORE_ITEM = ITEMS.register("spirit_frame_core",
            () -> new BlockItem(SPIRIT_FRAME_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_HEART = ITEMS.register("spirit_heart",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_STAIRS_ITEM = ITEMS.register("spirit_stairs",
            () -> new BlockItem(SPIRIT_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_SLAB_ITEM = ITEMS.register("spirit_slab",
            () -> new BlockItem(SPIRIT_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_FENCE_ITEM = ITEMS.register("spirit_fence",
            () -> new BlockItem(SPIRIT_FENCE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_FENCE_GATE_ITEM = ITEMS.register("spirit_fence_gate",
            () -> new BlockItem(SPIRIT_FENCE_GATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_DOOR_ITEM = ITEMS.register("spirit_door",
            () -> new BlockItem(SPIRIT_DOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_TRAPDOOR_ITEM = ITEMS.register("spirit_trapdoor",
            () -> new BlockItem(SPIRIT_TRAPDOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_PRESSURE_PLATE_ITEM = ITEMS.register("spirit_pressure_plate",
            () -> new BlockItem(SPIRIT_PRESSURE_PLATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_BUTTON_ITEM = ITEMS.register("spirit_button",
            () -> new BlockItem(SPIRIT_BUTTON.get(), new Item.Properties()));
    // ===== 血灵木套装物品 =====
    public static final RegistryObject<Item> BLOOD_LOG_ITEM = ITEMS.register("blood_log",
            () -> new BlockItem(BLOOD_LOG.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_LOG_STRIPPED_ITEM = ITEMS.register("blood_log_stripped",
            () -> new BlockItem(BLOOD_LOG_STRIPPED.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_LEAVES_ITEM = ITEMS.register("blood_leaves",
            () -> new BlockItem(BLOOD_LEAVES.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_SAPLING_ITEM = ITEMS.register("blood_sapling",
            () -> new BlockItem(BLOOD_SAPLING.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_PLANKS_ITEM = ITEMS.register("blood_planks",
            () -> new BlockItem(BLOOD_PLANKS.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_FRAME_ITEM = ITEMS.register("blood_frame",
            () -> new BlockItem(BLOOD_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_FRAME_CORE_ITEM = ITEMS.register("blood_frame_core",
            () -> new BlockItem(BLOOD_FRAME_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_HEART = ITEMS.register("blood_heart",
            () -> new Item(new Item.Properties()));
    // ===== 交界系列物品 =====
    public static final RegistryObject<Item> BOUNDARY_FRAME_ITEM = ITEMS.register("boundary_frame",
            () -> new BlockItem(BOUNDARY_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> BOUNDARY_FRAME_CORE_ITEM = ITEMS.register("boundary_frame_core",
            () -> new BlockItem(BOUNDARY_FRAME_CORE.get(), new Item.Properties()));
    // 交界之星：聚合台合成（下界之星为核心，生灵之心 + 血灵之心为材料），功能后续迭代
    public static final RegistryObject<Item> BOUNDARY_STAR = ITEMS.register("boundary_star",
            () -> new Item(new Item.Properties()));
    // 地城之门物品
    public static final RegistryObject<Item> DUNGEON_GATE_ITEM = ITEMS.register("dungeon_gate",
            () -> new BlockItem(DUNGEON_GATE.get(), new Item.Properties()));
    // 下层祭坛物品
    public static final RegistryObject<Item> DUNGEON_ALTAR_ITEM = ITEMS.register("dungeon_altar",
            () -> new BlockItem(DUNGEON_ALTAR.get(), new Item.Properties()));
    // 下层传送阵物品
    public static final RegistryObject<Item> DUNGEON_PAD_ITEM = ITEMS.register("dungeon_pad",
            () -> new BlockItem(DUNGEON_PAD.get(), new Item.Properties()));
    // 地城罗盘：右键显示最近竖井坐标与距离
    public static final RegistryObject<Item> DUNGEON_COMPASS = ITEMS.register("dungeon_compass",
            () -> new com.psionics.item.DungeonCompassItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BLOOD_STAIRS_ITEM = ITEMS.register("blood_stairs",
            () -> new BlockItem(BLOOD_STAIRS.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_SLAB_ITEM = ITEMS.register("blood_slab",
            () -> new BlockItem(BLOOD_SLAB.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_FENCE_ITEM = ITEMS.register("blood_fence",
            () -> new BlockItem(BLOOD_FENCE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_FENCE_GATE_ITEM = ITEMS.register("blood_fence_gate",
            () -> new BlockItem(BLOOD_FENCE_GATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_DOOR_ITEM = ITEMS.register("blood_door",
            () -> new BlockItem(BLOOD_DOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_TRAPDOOR_ITEM = ITEMS.register("blood_trapdoor",
            () -> new BlockItem(BLOOD_TRAPDOOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_PRESSURE_PLATE_ITEM = ITEMS.register("blood_pressure_plate",
            () -> new BlockItem(BLOOD_PRESSURE_PLATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_BUTTON_ITEM = ITEMS.register("blood_button",
            () -> new BlockItem(BLOOD_BUTTON.get(), new Item.Properties()));
    // 灵能金原石：挖灵脉掉落，融化机熔成熔融灵能金
    public static final RegistryObject<Item> RAW_SPIRIT_GOLD = ITEMS.register("raw_spirit_gold", () -> new Item(new Item.Properties()));
    // 纯净灵能金原石：灵能催化机提纯而成，高能粉碎机的原料
    public static final RegistryObject<Item> PURIFIED_SPIRIT_GOLD = ITEMS.register("purified_spirit_gold", () -> new Item(new Item.Properties()));
    // 灵能金锭：原石烧炼而成，科技侧材料，也能回炉融化
    public static final RegistryObject<Item> SPIRIT_GOLD_INGOT = ITEMS.register("spirit_gold_ingot", () -> new Item(new Item.Properties()));
    // 灵能粉：粉碎机把原石粉碎而成，烧炼成灵能金锭（1.5/2.5 倍产线的中间产物）；也能像红石粉一样铺在地上
    public static final RegistryObject<Item> SPIRIT_DUST = ITEMS.register("spirit_dust",
            () -> new BlockItem(SPIRIT_DUST_GROUND.get(), new Item.Properties()));
    // 灵能催化剂：灵能催化机的消耗品，2 原石 + 1 催化剂出 2 纯净原石
    public static final RegistryObject<Item> SPIRIT_CATALYST = ITEMS.register("spirit_catalyst", () -> new Item(new Item.Properties()));
    // 铸造模板：放铸造机模板格决定产物形状（不消耗）
    public static final RegistryObject<Item> COIN_MOLD = ITEMS.register("coin_mold",
            () -> new com.psionics.item.MoldItem(new Item.Properties().stacksTo(1)));
    // 灵脉探测器：右键扫描周围灵脉，提示方向、距离和纯度
    public static final RegistryObject<Item> SPIRIT_DETECTOR = ITEMS.register("spirit_detector",
            () -> new com.psionics.item.SpiritDetectorItem(new Item.Properties().stacksTo(1)));
    // 灵能透镜：手持可看见周围环境的含灵能量——魔法线的入口道具
    public static final RegistryObject<Item> SPIRIT_LENS = ITEMS.register("spirit_lens",
            () -> new com.psionics.item.SpiritLensItem(new Item.Properties().stacksTo(1)));
    // 灵能石板：放在灵能台座上充能的"电池板"，充好的石板能抬升环境灵气
    public static final RegistryObject<Item> SPIRIT_SLATE = ITEMS.register("spirit_slate",
            () -> new com.psionics.item.SpiritSlateItem(new Item.Properties().stacksTo(1)));
    // 灵能权杖：右键灵能台座切换充能模式
    public static final RegistryObject<Item> SPIRIT_WAND = ITEMS.register("spirit_wand",
            () -> new com.psionics.item.SpiritWandItem(new Item.Properties().stacksTo(1)));
    // 灵能枪：装填术式核心、消耗枪内灵能发射术式的单发武器
    public static final RegistryObject<Item> SPIRIT_GUN = ITEMS.register("spirit_gun",
            () -> new com.psionics.item.SpiritGunItem(new Item.Properties().stacksTo(1)));
    // 创造术士发射器：创造档手持发射器，无限灵能，其余能力与普通版一致（无配方，创造栏获取）
    public static final RegistryObject<Item> CREATIVE_SPIRIT_GUN = ITEMS.register("creative_spirit_gun",
            () -> new com.psionics.item.CreativeSpiritGunItem(new Item.Properties().stacksTo(1)));
    // 术式核心：聚合台合成的"提前编辑好的术式"，装进灵能枪决定弹道效果
    public static final RegistryObject<Item> SPELL_CORE_BOLT = ITEMS.register("spell_core_bolt",
            () -> new com.psionics.item.SpellCoreItem("bolt", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPELL_CORE_BURN = ITEMS.register("spell_core_burn",
            () -> new com.psionics.item.SpellCoreItem("burn", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPELL_CORE_HEAL = ITEMS.register("spell_core_heal",
            () -> new com.psionics.item.SpellCoreItem("heal", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPELL_CORE_BLINK = ITEMS.register("spell_core_blink",
            () -> new com.psionics.item.SpellCoreItem("blink", new Item.Properties().stacksTo(1)));
    // 术式片段：PSI 风格拼装术式的图样，效果片段与修饰符片段，编辑台画布上摆放连线
    public static final RegistryObject<Item> SPELL_PIECE_BOLT = ITEMS.register("spell_piece_bolt",
            () -> new com.psionics.item.SpellPieceItem("bolt", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_BURN = ITEMS.register("spell_piece_burn",
            () -> new com.psionics.item.SpellPieceItem("burn", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_HEAL = ITEMS.register("spell_piece_heal",
            () -> new com.psionics.item.SpellPieceItem("heal", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_BLINK = ITEMS.register("spell_piece_blink",
            () -> new com.psionics.item.SpellPieceItem("blink", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_SPIRIT_BALL = ITEMS.register("spell_piece_spirit_ball",
            () -> new com.psionics.item.SpellPieceItem("spirit_ball", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_DAMAGE_UP = ITEMS.register("spell_piece_damage_up",
            () -> new com.psionics.item.SpellPieceItem("damage_up", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_RADIUS = ITEMS.register("spell_piece_radius",
            () -> new com.psionics.item.SpellPieceItem("radius", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_PIERCE = ITEMS.register("spell_piece_pierce",
            () -> new com.psionics.item.SpellPieceItem("pierce", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_MULTISHOT = ITEMS.register("spell_piece_multishot",
            () -> new com.psionics.item.SpellPieceItem("multishot", new Item.Properties().stacksTo(16)));
    // 1.50.0 新增片段：落雷/浮空/灵盾/缠绕（效果）+ 双唱/延续/节流/迅捷（函数类修饰符）
    public static final RegistryObject<Item> SPELL_PIECE_SMITE = ITEMS.register("spell_piece_smite",
            () -> new com.psionics.item.SpellPieceItem("smite", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_LEVITATE = ITEMS.register("spell_piece_levitate",
            () -> new com.psionics.item.SpellPieceItem("levitate", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_WARD = ITEMS.register("spell_piece_ward",
            () -> new com.psionics.item.SpellPieceItem("ward", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_SNARE = ITEMS.register("spell_piece_snare",
            () -> new com.psionics.item.SpellPieceItem("snare", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_TWIN = ITEMS.register("spell_piece_twin",
            () -> new com.psionics.item.SpellPieceItem("twin", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_EXTEND = ITEMS.register("spell_piece_extend",
            () -> new com.psionics.item.SpellPieceItem("extend", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_EFFICIENCY = ITEMS.register("spell_piece_efficiency",
            () -> new com.psionics.item.SpellPieceItem("efficiency", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_SWIFTNESS = ITEMS.register("spell_piece_swiftness",
            () -> new com.psionics.item.SpellPieceItem("swiftness", new Item.Properties().stacksTo(16)));
    // 参数片段（PSI 式函数求值）：紧挨效果摆放即被吃掉，决定效果的目标/位置
    public static final RegistryObject<Item> SPELL_PIECE_SELECTOR_TARGET = ITEMS.register("spell_piece_selector_target",
            () -> new com.psionics.item.SpellPieceItem("selector_target", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_SELECTOR_CASTER = ITEMS.register("spell_piece_selector_caster",
            () -> new com.psionics.item.SpellPieceItem("selector_caster", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_VECTOR_HIT = ITEMS.register("spell_piece_vector_hit",
            () -> new com.psionics.item.SpellPieceItem("vector_hit", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SPELL_PIECE_VECTOR_CASTER = ITEMS.register("spell_piece_vector_caster",
            () -> new com.psionics.item.SpellPieceItem("vector_caster", new Item.Properties().stacksTo(16)));
    // 抄录石板：蹲下右键编辑台抄录画布术式，与空术式弹合成出编译好的术式弹（石板不消耗）
    public static final RegistryObject<Item> TRANSCRIPTION_SLATE = ITEMS.register("transcription_slate",
            () -> new com.psionics.item.TranscriptionSlateItem(new Item.Properties().stacksTo(1)));
    // 抄录合成序列化器：石板 + 空术式弹 → 带术式图的术式弹
    public static final RegistryObject<RecipeSerializer<?>> TRANSCRIBE_SERIALIZER =
            RECIPE_SERIALIZERS.register("transcribe", com.psionics.recipe.TranscribeRecipe.Serializer::new);
    // 灵能染色器：手持右键灵能枪换色（借鉴 PSI Colorizer），能量条与弹体颜色跟着变
    public static final RegistryObject<Item> SPIRIT_COLORIZER_RED = ITEMS.register("spirit_colorizer_red",
            () -> new com.psionics.item.SpiritColorizerItem("red", 0xFF5040, "炽焰红", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPIRIT_COLORIZER_AZURE = ITEMS.register("spirit_colorizer_azure",
            () -> new com.psionics.item.SpiritColorizerItem("azure", 0x4070FF, "幽蓝", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPIRIT_COLORIZER_EMERALD = ITEMS.register("spirit_colorizer_emerald",
            () -> new com.psionics.item.SpiritColorizerItem("emerald", 0x35E88C, "翡翠绿", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SPIRIT_COLORIZER_GOLD = ITEMS.register("spirit_colorizer_gold",
            () -> new com.psionics.item.SpiritColorizerItem("gold", 0xFFC845, "辉金", new Item.Properties().stacksTo(1)));
    // 空术式弹：术法编辑台的原料
    public static final RegistryObject<Item> BLANK_SPELL_ROUND = ITEMS.register("blank_spell_round",
            () -> new Item(new Item.Properties().stacksTo(64)));
    // 术式弹：编辑好的术式弹药，装进术士发射器弹匣
    public static final RegistryObject<Item> SPELL_ROUND = ITEMS.register("spell_round",
            () -> new com.psionics.item.SpellRoundItem(new Item.Properties().stacksTo(1)));
    // 枪械插件：弹匣/核心各三档，在武器配置台换装（不消耗，可降级互换）
    public static final RegistryObject<Item> MAG_PLUGIN_BASIC = ITEMS.register("mag_plugin_basic",
            () -> new com.psionics.item.GunPluginItem("mag", "basic", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MAG_PLUGIN_MEDIUM = ITEMS.register("mag_plugin_medium",
            () -> new com.psionics.item.GunPluginItem("mag", "medium", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MAG_PLUGIN_ADVANCED = ITEMS.register("mag_plugin_advanced",
            () -> new com.psionics.item.GunPluginItem("mag", "advanced", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CORE_PLUGIN_BASIC = ITEMS.register("core_plugin_basic",
            () -> new com.psionics.item.GunPluginItem("core", "basic", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CORE_PLUGIN_MEDIUM = ITEMS.register("core_plugin_medium",
            () -> new com.psionics.item.GunPluginItem("core", "medium", new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CORE_PLUGIN_ADVANCED = ITEMS.register("core_plugin_advanced",
            () -> new com.psionics.item.GunPluginItem("core", "advanced", new Item.Properties().stacksTo(1)));
    // 创造灵能石板：创造模式专用，供能不消耗
    public static final RegistryObject<Item> CREATIVE_SPIRIT_SLATE = ITEMS.register("creative_spirit_slate",
            () -> new com.psionics.item.CreativeSpiritSlateItem(new Item.Properties().stacksTo(1)));
    // 灵能弹：灵能枪发射的术式投射物
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritBulletEntity>> SPIRIT_BULLET =
            ENTITIES.register("spirit_bullet", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritBulletEntity>of(com.psionics.entity.SpiritBulletEntity::new,
                            net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(64).updateInterval(2)
                    .build("spirit_bullet"));
    // ===== 遗迹与怪物系统 =====
    // 灵纹守卫：灵能遗迹的看守石像怪
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritGuardianEntity>> SPIRIT_GUARDIAN =
            ENTITIES.register("spirit_guardian", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritGuardianEntity>of(com.psionics.entity.SpiritGuardianEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.8F, 1.9F).clientTrackingRange(10)
                    .build("spirit_guardian"));
    // 灵纹守卫刷怪蛋
    public static final RegistryObject<Item> SPIRIT_GUARDIAN_SPAWN_EGG = ITEMS.register("spirit_guardian_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(SPIRIT_GUARDIAN, 0x3a3f4a, 0x4fd8e8,
                    new Item.Properties()));
    // ===== 血灵之森怪物 =====
    // 血藤尸：伏击型，趴伏伪装、贴近暴起扑咬并减速
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.BloodVineCorpseEntity>> BLOOD_VINE_CORPSE =
            ENTITIES.register("blood_vine_corpse", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.BloodVineCorpseEntity>of(com.psionics.entity.BloodVineCorpseEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.7F, 1.4F).clientTrackingRange(10)
                    .build("blood_vine_corpse"));
    public static final RegistryObject<Item> BLOOD_VINE_CORPSE_SPAWN_EGG = ITEMS.register("blood_vine_corpse_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(BLOOD_VINE_CORPSE, 0x4a3b2a, 0x9b1e1e,
                    new Item.Properties()));
    // 血骨射手：远程型，血箭流血、边射边退
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.BloodBoneArcherEntity>> BLOOD_BONE_ARCHER =
            ENTITIES.register("blood_bone_archer", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.BloodBoneArcherEntity>of(com.psionics.entity.BloodBoneArcherEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10)
                    .build("blood_bone_archer"));
    public static final RegistryObject<Item> BLOOD_BONE_ARCHER_SPAWN_EGG = ITEMS.register("blood_bone_archer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(BLOOD_BONE_ARCHER, 0xd8d3c0, 0x9b1e1e,
                    new Item.Properties()));
    // 血雾妖：自爆骚扰型，成群漂浮、靠近自爆出血雾
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.BloodWispEntity>> BLOOD_WISP =
            ENTITIES.register("blood_wisp", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.BloodWispEntity>of(com.psionics.entity.BloodWispEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.5F, 0.5F).clientTrackingRange(10)
                    .build("blood_wisp"));
    public static final RegistryObject<Item> BLOOD_WISP_SPAWN_EGG = ITEMS.register("blood_wisp_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(BLOOD_WISP, 0x8b1010, 0xe05050,
                    new Item.Properties()));
    // 血林之母：精英首领型树人，召唤血藤尸、半血狂暴
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.BloodForestMatriarchEntity>> BLOOD_FOREST_MATRIARCH =
            ENTITIES.register("blood_forest_matriarch", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.BloodForestMatriarchEntity>of(com.psionics.entity.BloodForestMatriarchEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(1.4F, 2.8F).clientTrackingRange(10)
                    .build("blood_forest_matriarch"));
    public static final RegistryObject<Item> BLOOD_FOREST_MATRIARCH_SPAWN_EGG = ITEMS.register("blood_forest_matriarch_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(BLOOD_FOREST_MATRIARCH, 0x3d2b1a, 0x9b1e1e,
                    new Item.Properties()));
    // ===== 生灵之地生物 =====
    // 灵鹿：被动生物，成群漫步，掉落灵能粉
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritDeerEntity>> SPIRIT_DEER =
            ENTITIES.register("spirit_deer", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritDeerEntity>of(com.psionics.entity.SpiritDeerEntity::new,
                            net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.9F, 1.6F).clientTrackingRange(10)
                    .build("spirit_deer"));
    public static final RegistryObject<Item> SPIRIT_DEER_SPAWN_EGG = ITEMS.register("spirit_deer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(SPIRIT_DEER, 0xd8f0ee, 0x4fd8e8,
                    new Item.Properties()));
    // 灵蝶：氛围生物，飘浮光点
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritButterflyEntity>> SPIRIT_BUTTERFLY =
            ENTITIES.register("spirit_butterfly", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritButterflyEntity>of(com.psionics.entity.SpiritButterflyEntity::new,
                            net.minecraft.world.entity.MobCategory.AMBIENT)
                    .sized(0.4F, 0.4F).clientTrackingRange(10)
                    .build("spirit_butterfly"));
    public static final RegistryObject<Item> SPIRIT_BUTTERFLY_SPAWN_EGG = ITEMS.register("spirit_butterfly_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(SPIRIT_BUTTERFLY, 0x9be8e0, 0x4fd8e8,
                    new Item.Properties()));
    // 灵卫：近战守卫，石质躯体
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritWardenEntity>> SPIRIT_WARDEN =
            ENTITIES.register("spirit_warden", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritWardenEntity>of(com.psionics.entity.SpiritWardenEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.8F, 2.0F).clientTrackingRange(10)
                    .build("spirit_warden"));
    public static final RegistryObject<Item> SPIRIT_WARDEN_SPAWN_EGG = ITEMS.register("spirit_warden_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(SPIRIT_WARDEN, 0x6a7580, 0x4fd8e8,
                    new Item.Properties()));
    // 灵射手：远程骚扰，灵能弹 + 缠绕弹
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.SpiritArcherEntity>> SPIRIT_ARCHER =
            ENTITIES.register("spirit_archer", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.SpiritArcherEntity>of(com.psionics.entity.SpiritArcherEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10)
                    .build("spirit_archer"));
    public static final RegistryObject<Item> SPIRIT_ARCHER_SPAWN_EGG = ITEMS.register("spirit_archer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(SPIRIT_ARCHER, 0x2e4a4a, 0x4fd8e8,
                    new Item.Properties()));
    // 古树之灵：稀有精英，覆苔古树巨灵
    public static final RegistryObject<net.minecraft.world.entity.EntityType<com.psionics.entity.AncientTreeSpiritEntity>> ANCIENT_TREE_SPIRIT =
            ENTITIES.register("ancient_tree_spirit", () -> net.minecraft.world.entity.EntityType.Builder
                    .<com.psionics.entity.AncientTreeSpiritEntity>of(com.psionics.entity.AncientTreeSpiritEntity::new,
                            net.minecraft.world.entity.MobCategory.MONSTER)
                    .sized(1.4F, 2.8F).clientTrackingRange(10)
                    .build("ancient_tree_spirit"));
    public static final RegistryObject<Item> ANCIENT_TREE_SPIRIT_SPAWN_EGG = ITEMS.register("ancient_tree_spirit_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ANCIENT_TREE_SPIRIT, 0x4a5a3a, 0x4fd8e8,
                    new Item.Properties()));
    // 灵能高度调整器：右键灵能台座循环调整展示物高度
    public static final RegistryObject<Item> SPIRIT_HEIGHT_ADJUSTER = ITEMS.register("spirit_height_adjuster",
            () -> new com.psionics.item.SpiritHeightAdjusterItem(new Item.Properties().stacksTo(1)));
    // 灵脉注入石板物品形态
    public static final RegistryObject<Item> SPIRIT_INJECTOR_ITEM = ITEMS.register("spirit_injector",
            () -> new BlockItem(SPIRIT_INJECTOR.get(), new Item.Properties()));
    // 涌泉物品形态（无合成，只能演化获得；创造栏可取）
    public static final RegistryObject<Item> SPIRIT_SPRING_ITEM = ITEMS.register("spirit_spring",
            () -> new com.psionics.item.SpiritSpringBlockItem(SPIRIT_SPRING.get(), new Item.Properties()));
    // 术式发射器物品形态
    public static final RegistryObject<Item> SPELL_EMITTER_ITEM = ITEMS.register("spell_emitter",
            () -> new BlockItem(SPELL_EMITTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPELL_EMITTER_ADVANCED_ITEM = ITEMS.register("spell_emitter_advanced",
            () -> new BlockItem(SPELL_EMITTER_ADVANCED.get(), new Item.Properties()));
    // 术式中继器物品形态
    public static final RegistryObject<Item> SPELL_RELAY_ITEM = ITEMS.register("spell_relay",
            () -> new BlockItem(SPELL_RELAY.get(), new Item.Properties()));
    // 多相中继器物品形态
    public static final RegistryObject<Item> SPELL_RELAY_MULTI_ITEM = ITEMS.register("spell_relay_multi",
            () -> new BlockItem(SPELL_RELAY_MULTI.get(), new Item.Properties()));
    // 术式增幅水晶：嵌入发射器，每颗射程 +8、耗能 -10%（最多 3 颗）
    public static final RegistryObject<Item> SPELL_AMPLIFIER = ITEMS.register("spell_amplifier",
            () -> new com.psionics.item.SpellAmplifierItem(new Item.Properties().stacksTo(16)));
    // 灵气粒子：手持透镜时周围飘的半透明蓝色光点，让含灵能量"看得见"
    public static final RegistryObject<SimpleParticleType> SPIRIT_MOTE = PARTICLE_TYPES.register("spirit_mote",
            () -> new SimpleParticleType(false));
    // 灵能光束粒子：加色发光渲染，颜色/尺寸由灵能枪的染色决定
    public static final RegistryObject<ParticleType<com.psionics.particle.SpiritBeamOptions>> SPIRIT_BEAM =
            PARTICLE_TYPES.register("spirit_beam", () -> new ParticleType<com.psionics.particle.SpiritBeamOptions>(
                    false, com.psionics.particle.SpiritBeamOptions.DESERIALIZER) {
                @Override
                public com.mojang.serialization.Codec<com.psionics.particle.SpiritBeamOptions> codec() {
                    return com.mojang.serialization.Codec.unit(
                            new com.psionics.particle.SpiritBeamOptions(this, 0x40E0FF, 1.0F));
                }
            });
    // 通用多方块基座物品形态
    public static final RegistryObject<Item> MACHINE_FRAME_ITEM = ITEMS.register("machine_frame",
            () -> new BlockItem(MACHINE_FRAME.get(), new Item.Properties()));
    public static final RegistryObject<Item> HARVESTER_CORE_ITEM = ITEMS.register("spirit_harvester_core",
            () -> new BlockItem(HARVESTER_CORE.get(), new Item.Properties()));
    // 灵脉泉源物品形态
    public static final RegistryObject<Item> SPIRIT_SOURCE_ITEM = ITEMS.register("spirit_source",
            () -> new BlockItem(SPIRIT_SOURCE.get(), new Item.Properties()));
    // 灵能扩散核心物品形态
    public static final RegistryObject<Item> SPIRIT_DIFFUSER_ITEM = ITEMS.register("spirit_diffuser_core",
            () -> new BlockItem(SPIRIT_DIFFUSER.get(), new Item.Properties()));
    // 灵能台座物品形态
    public static final RegistryObject<Item> SPIRIT_PEDESTAL_ITEM = ITEMS.register("spirit_pedestal",
            () -> new BlockItem(SPIRIT_PEDESTAL.get(), new Item.Properties()));
    // 升级模块：插进基座拐角插孔，同种叠加，潜行空手右键取出
    public static final RegistryObject<Item> SPEED_MODULE = ITEMS.register("speed_module",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ENERGY_MODULE = ITEMS.register("energy_module",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> FORTUNE_MODULE = ITEMS.register("fortune_module",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SILK_MODULE = ITEMS.register("silk_module",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> INGOT_MOLD = ITEMS.register("ingot_mold",
            () -> new com.psionics.item.MoldItem(new Item.Properties().stacksTo(1)));
    // 灵能吊坠：魔法侧饰品，穿戴持续回血；合成消耗灵能金（货币消耗口）
    public static final RegistryObject<Item> SPIRIT_PENDANT = ITEMS.register("spirit_pendant",
            () -> net.minecraftforge.fml.ModList.get().isLoaded("curios")
                    ? com.psionics.curse.CuriosItemBridge.pendant(new Item.Properties().stacksTo(1))
                    : new SpiritPendantItem(new Item.Properties().stacksTo(1)));
    // 扳手：右键机器/管道切换每个面的输入输出模式
    public static final RegistryObject<Item> WRENCH = ITEMS.register("wrench",
            () -> new WrenchItem(new Item.Properties().stacksTo(1)));
    // 穷神之戒：装备到饰品栏（Curios）后，你放下的机器全被诅咒
    public static final RegistryObject<Item> POVERTY_RING = ITEMS.register("poverty_ring",
            () -> net.minecraftforge.fml.ModList.get().isLoaded("curios")
                    ? com.psionics.curse.CuriosItemBridge.ring(new Item.Properties().stacksTo(1))
                    : new PovertyRingItem(new Item.Properties().stacksTo(1)));
    // 财神符：装备到饰品栏（Curios）后，和穷神之戒一起把诅咒翻转为增益
    public static final RegistryObject<Item> FORTUNE_TALISMAN = ITEMS.register("fortune_talisman",
            () -> net.minecraftforge.fml.ModList.get().isLoaded("curios")
                    ? com.psionics.curse.CuriosItemBridge.talisman(new Item.Properties().stacksTo(1))
                    : new FortuneTalismanItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GOLD_COIN_GENERATOR_ITEM = ITEMS.register("gold_coin_generator",
            () -> new BlockItem(GOLD_COIN_GENERATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> GOLD_FURNACE_ITEM = ITEMS.register("gold_furnace",
            () -> new BlockItem(GOLD_FURNACE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GOLD_COIN_MELTER_ITEM = ITEMS.register("gold_coin_melter",
            () -> new BlockItem(GOLD_COIN_MELTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> GOLD_COIN_MINT_ITEM = ITEMS.register("gold_coin_mint",
            () -> new BlockItem(GOLD_COIN_MINT.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_TANK_ITEM = ITEMS.register("fluid_tank",
            () -> new BlockItem(FLUID_TANK.get(), new Item.Properties()));
    public static final RegistryObject<Item> FLUID_PIPE_ITEM = ITEMS.register("fluid_pipe",
            () -> new BlockItem(FLUID_PIPE.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_VALVE_ITEM = ITEMS.register("pipe_valve",
            () -> new BlockItem(PIPE_VALVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_FILTER_ITEM = ITEMS.register("pipe_filter",
            () -> new BlockItem(PIPE_FILTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_BOOSTER_ITEM = ITEMS.register("pipe_booster",
            () -> new BlockItem(PIPE_BOOSTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ITEM_PIPE_ITEM = ITEMS.register("item_pipe",
            () -> new BlockItem(ITEM_PIPE.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_ITEM_FILTER_ITEM = ITEMS.register("pipe_item_filter",
            () -> new BlockItem(PIPE_ITEM_FILTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> PIPE_ITEM_BOOSTER_ITEM = ITEMS.register("pipe_item_booster",
            () -> new BlockItem(PIPE_ITEM_BOOSTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> GOLD_VAULT_ITEM = ITEMS.register("gold_vault",
            () -> new BlockItem(GOLD_VAULT.get(), new Item.Properties()));
    public static final RegistryObject<Item> STORAGE_DRAWER_ITEM = ITEMS.register("storage_drawer",
            () -> new BlockItem(STORAGE_DRAWER.get(), new Item.Properties()));
    // 灵能粉碎机两档的物品形态
    public static final RegistryObject<Item> SPIRIT_CRUSHER_ITEM = ITEMS.register("spirit_crusher",
            () -> new BlockItem(SPIRIT_CRUSHER.get(), new Item.Properties()));
    public static final RegistryObject<Item> SPIRIT_CRUSHER_ADVANCED_ITEM = ITEMS.register("spirit_crusher_advanced",
            () -> new BlockItem(SPIRIT_CRUSHER_ADVANCED.get(), new Item.Properties()));
    // 灵能催化机的物品形态
    public static final RegistryObject<Item> SPIRIT_CATALYZER_ITEM = ITEMS.register("spirit_catalyzer",
            () -> new BlockItem(SPIRIT_CATALYZER.get(), new Item.Properties()));
    // 灵能还原机的物品形态
    public static final RegistryObject<Item> SPIRIT_RESTORER_ITEM = ITEMS.register("spirit_restorer",
            () -> new BlockItem(SPIRIT_RESTORER.get(), new Item.Properties()));
    // 灵能固化机的物品形态
    public static final RegistryObject<Item> SPIRIT_SOLIDIFIER_ITEM = ITEMS.register("spirit_solidifier",
            () -> new BlockItem(SPIRIT_SOLIDIFIER.get(), new Item.Properties()));
    // 武器配置台的物品形态
    public static final RegistryObject<Item> WEAPON_CONFIG_TABLE_ITEM = ITEMS.register("weapon_config_table",
            () -> new BlockItem(WEAPON_CONFIG_TABLE.get(), new Item.Properties()));
    // 术法编辑台的物品形态
    public static final RegistryObject<Item> SPELL_EDITING_TABLE_ITEM = ITEMS.register("spell_editing_table",
            () -> new BlockItem(SPELL_EDITING_TABLE.get(), new Item.Properties()));

    // ===== 液态钱币：真正的流体，融化机产出、铸造机消耗 =====
    public static final RegistryObject<FluidType> MOLTEN_COIN_FLUID_TYPE = FLUID_TYPES.register("molten_coin",
            () -> new MoltenCoinFluidType(FluidType.Properties.create()
                    .density(3000).viscosity(3000).temperature(900)
                    .canExtinguish(false).canHydrate(false).supportsBoating(false)));
    public static final RegistryObject<Fluid> MOLTEN_COIN = FLUIDS.register("molten_coin",
            () -> new ForgeFlowingFluid.Source(moltenCoinProps()));
    public static final RegistryObject<Fluid> MOLTEN_COIN_FLOWING = FLUIDS.register("molten_coin_flowing",
            () -> new ForgeFlowingFluid.Flowing(moltenCoinProps()));
    public static final RegistryObject<LiquidBlock> MOLTEN_COIN_BLOCK = BLOCKS.register("molten_coin",
            () -> new LiquidBlock(() -> (FlowingFluid) MOLTEN_COIN.get(),
                    BlockBehaviour.Properties.of().noCollission().strength(100.0F).noLootTable().replaceable()));

    private static ForgeFlowingFluid.Properties moltenCoinProps() {
        return new ForgeFlowingFluid.Properties(MOLTEN_COIN_FLUID_TYPE, MOLTEN_COIN, MOLTEN_COIN_FLOWING)
                .bucket(MOLTEN_COIN_BUCKET).block(MOLTEN_COIN_BLOCK)
                .slopeFindDistance(2).explosionResistance(100.0F);
    }

    public static final RegistryObject<Item> MOLTEN_COIN_BUCKET = ITEMS.register("molten_coin_bucket",
            () -> new BucketItem(MOLTEN_COIN, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

    // ===== 创造模式物品栏：科技线（金币机器）与魔法线（灵能）分成两个标签页 =====
    public static final RegistryObject<CreativeModeTab> TECH_TAB = CREATIVE_TABS.register("tech", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.goldworks_tech"))
            .icon(() -> new ItemStack(GOLD_COIN.get()))
            .displayItems((params, output) -> {
                output.accept(GOLD_COIN.get());
                output.accept(ASH.get());
                output.accept(ASH_FAST.get());
                output.accept(ASH_SLOW.get());
                output.accept(WRENCH.get());
                output.accept(MACHINE_FRAME_ITEM.get());
                output.accept(HARVESTER_CORE_ITEM.get());
                output.accept(SPEED_MODULE.get());
                output.accept(ENERGY_MODULE.get());
                output.accept(FORTUNE_MODULE.get());
                output.accept(SILK_MODULE.get());
                output.accept(COIN_MOLD.get());
                output.accept(INGOT_MOLD.get());
                output.accept(GOLD_COIN_GENERATOR_ITEM.get());
                output.accept(GOLD_FURNACE_ITEM.get());
                output.accept(GOLD_COIN_MELTER_ITEM.get());
                output.accept(GOLD_COIN_MINT_ITEM.get());
                output.accept(MOLTEN_COIN_BUCKET.get());
                output.accept(FLUID_TANK_ITEM.get());
                output.accept(FLUID_PIPE_ITEM.get());
                output.accept(PIPE_VALVE_ITEM.get());
                output.accept(PIPE_FILTER_ITEM.get());
                output.accept(PIPE_BOOSTER_ITEM.get());
                output.accept(ITEM_PIPE_ITEM.get());
                output.accept(PIPE_ITEM_FILTER_ITEM.get());
                output.accept(PIPE_ITEM_BOOSTER_ITEM.get());
                output.accept(GOLD_VAULT_ITEM.get());
                output.accept(STORAGE_DRAWER_ITEM.get());
                output.accept(SPIRIT_CRUSHER_ITEM.get());
                output.accept(SPIRIT_CRUSHER_ADVANCED_ITEM.get());
                output.accept(SPIRIT_CATALYZER_ITEM.get());
                output.accept(SPIRIT_RESTORER_ITEM.get());
                output.accept(SPIRIT_SOLIDIFIER_ITEM.get());
            })
            .build());

    public static final RegistryObject<CreativeModeTab> SPIRIT_TAB = CREATIVE_TABS.register("spirit", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.goldworks_spirit"))
            .icon(() -> new ItemStack(SPIRIT_LENS.get()))
            .displayItems((params, output) -> {
                output.accept(SPIRIT_PENDANT.get());
                output.accept(SPIRIT_AGGREGATION_TABLE_ITEM.get());
                // 建筑装饰方块
                output.accept(SPIRIT_STONE_ITEM.get());
                output.accept(SPIRIT_STONE_BRICKS_ITEM.get());
                output.accept(CHISELED_SPIRIT_STONE_ITEM.get());
                output.accept(SPIRIT_PILLAR_ITEM.get());
                output.accept(SPIRIT_GOLD_BLOCK_ITEM.get());
                output.accept(SPIRIT_CRYSTAL_BLOCK_ITEM.get());
                output.accept(SPIRIT_LAMP_ITEM.get());
                output.accept(SPIRIT_STONE_STAIRS_ITEM.get());
                output.accept(SPIRIT_STONE_SLAB_ITEM.get());
                output.accept(SPIRIT_STONE_BRICK_STAIRS_ITEM.get());
                output.accept(SPIRIT_STONE_BRICK_SLAB_ITEM.get());
                // 生灵木 / 血灵木套装
                output.accept(SPIRIT_LOG_ITEM.get());
                output.accept(SPIRIT_LOG_STRIPPED_ITEM.get());
                output.accept(SPIRIT_LEAVES_ITEM.get());
                output.accept(SPIRIT_SAPLING_ITEM.get());
                output.accept(SPIRIT_PLANKS_ITEM.get());
                output.accept(SPIRIT_FRAME_ITEM.get());
                output.accept(SPIRIT_FRAME_CORE_ITEM.get());
                output.accept(SPIRIT_HEART.get());
                if (HAS_IRONS_SPELLBOOKS) {
                    output.accept(SPIRIT_MANA_POTION.get());
                }
                output.accept(POTION_INFUSER_ITEM.get());
                output.accept(SPIRIT_STAIRS_ITEM.get());
                output.accept(SPIRIT_SLAB_ITEM.get());
                output.accept(SPIRIT_FENCE_ITEM.get());
                output.accept(SPIRIT_FENCE_GATE_ITEM.get());
                output.accept(SPIRIT_DOOR_ITEM.get());
                output.accept(SPIRIT_TRAPDOOR_ITEM.get());
                output.accept(SPIRIT_PRESSURE_PLATE_ITEM.get());
                output.accept(SPIRIT_BUTTON_ITEM.get());
                output.accept(BLOOD_LOG_ITEM.get());
                output.accept(BLOOD_LOG_STRIPPED_ITEM.get());
                output.accept(BLOOD_LEAVES_ITEM.get());
                output.accept(BLOOD_SAPLING_ITEM.get());
                output.accept(BLOOD_PLANKS_ITEM.get());
                output.accept(BLOOD_FRAME_ITEM.get());
                output.accept(BLOOD_FRAME_CORE_ITEM.get());
                output.accept(BLOOD_HEART.get());
                output.accept(BOUNDARY_FRAME_ITEM.get());
                output.accept(BOUNDARY_FRAME_CORE_ITEM.get());
                output.accept(BOUNDARY_STAR.get());
                output.accept(DUNGEON_GATE_ITEM.get());
                output.accept(DUNGEON_ALTAR_ITEM.get());
                output.accept(DUNGEON_PAD_ITEM.get());
                output.accept(DUNGEON_COMPASS.get());
                output.accept(BLOOD_STAIRS_ITEM.get());
                output.accept(BLOOD_SLAB_ITEM.get());
                output.accept(BLOOD_FENCE_ITEM.get());
                output.accept(BLOOD_FENCE_GATE_ITEM.get());
                output.accept(BLOOD_DOOR_ITEM.get());
                output.accept(BLOOD_TRAPDOOR_ITEM.get());
                output.accept(BLOOD_PRESSURE_PLATE_ITEM.get());
                output.accept(BLOOD_BUTTON_ITEM.get());
                // 遗迹与怪物
                output.accept(SPIRIT_GUARDIAN_SPAWN_EGG.get());
                // 血灵之森怪物刷怪蛋
                output.accept(BLOOD_VINE_CORPSE_SPAWN_EGG.get());
                output.accept(BLOOD_BONE_ARCHER_SPAWN_EGG.get());
                output.accept(BLOOD_WISP_SPAWN_EGG.get());
                output.accept(BLOOD_FOREST_MATRIARCH_SPAWN_EGG.get());
                // 生灵之地生物刷怪蛋
                output.accept(SPIRIT_DEER_SPAWN_EGG.get());
                output.accept(SPIRIT_BUTTERFLY_SPAWN_EGG.get());
                output.accept(SPIRIT_WARDEN_SPAWN_EGG.get());
                output.accept(SPIRIT_ARCHER_SPAWN_EGG.get());
                output.accept(ANCIENT_TREE_SPIRIT_SPAWN_EGG.get());
                output.accept(POVERTY_RING.get());
                output.accept(FORTUNE_TALISMAN.get());
                output.accept(RAW_SPIRIT_GOLD.get());
                output.accept(com.psionics.GoldWorks.PURIFIED_SPIRIT_GOLD.get());
                output.accept(SPIRIT_GOLD_INGOT.get());
                output.accept(com.psionics.GoldWorks.SPIRIT_DUST.get());
                output.accept(com.psionics.GoldWorks.SPIRIT_CATALYST.get());
                output.accept(SPIRIT_DETECTOR.get());
                output.accept(SPIRIT_LENS.get());
                output.accept(SPIRIT_SLATE.get());
                output.accept(SPIRIT_WAND.get());
                output.accept(SPIRIT_GUN.get());
                output.accept(CREATIVE_SPIRIT_GUN.get());
                output.accept(SPELL_CORE_BOLT.get());
                output.accept(SPELL_CORE_BURN.get());
                output.accept(SPELL_CORE_HEAL.get());
                output.accept(SPELL_CORE_BLINK.get());
                // 术式片段：四种效果 + 四种修饰符
                output.accept(SPELL_PIECE_BOLT.get());
                output.accept(SPELL_PIECE_BURN.get());
                output.accept(SPELL_PIECE_HEAL.get());
                output.accept(SPELL_PIECE_BLINK.get());
                output.accept(SPELL_PIECE_SPIRIT_BALL.get());
                output.accept(SPELL_PIECE_DAMAGE_UP.get());
                output.accept(SPELL_PIECE_RADIUS.get());
                output.accept(SPELL_PIECE_PIERCE.get());
                output.accept(SPELL_PIECE_MULTISHOT.get());
                output.accept(SPELL_PIECE_SMITE.get());
                output.accept(SPELL_PIECE_LEVITATE.get());
                output.accept(SPELL_PIECE_WARD.get());
                output.accept(SPELL_PIECE_SNARE.get());
                output.accept(SPELL_PIECE_TWIN.get());
                output.accept(SPELL_PIECE_EXTEND.get());
                output.accept(SPELL_PIECE_EFFICIENCY.get());
                output.accept(SPELL_PIECE_SWIFTNESS.get());
                // 参数片段：选择符与向量
                output.accept(SPELL_PIECE_SELECTOR_TARGET.get());
                output.accept(SPELL_PIECE_SELECTOR_CASTER.get());
                output.accept(SPELL_PIECE_VECTOR_HIT.get());
                output.accept(SPELL_PIECE_VECTOR_CASTER.get());
                output.accept(TRANSCRIPTION_SLATE.get());
                output.accept(SPIRIT_COLORIZER_RED.get());
                output.accept(SPIRIT_COLORIZER_AZURE.get());
                output.accept(SPIRIT_COLORIZER_EMERALD.get());
                output.accept(SPIRIT_COLORIZER_GOLD.get());
                // 术法弹药线：空术式弹、四种编辑好的术式弹、六种枪械插件、创造石板、两张工作台
                output.accept(BLANK_SPELL_ROUND.get());
                for (String sp : new String[]{"bolt", "burn", "heal", "blink"}) {
                    ItemStack s = new ItemStack(SPELL_ROUND.get());
                    s.getOrCreateTag().putString("Spell", sp);
                    output.accept(s);
                }
                output.accept(MAG_PLUGIN_BASIC.get());
                output.accept(MAG_PLUGIN_MEDIUM.get());
                output.accept(MAG_PLUGIN_ADVANCED.get());
                output.accept(CORE_PLUGIN_BASIC.get());
                output.accept(CORE_PLUGIN_MEDIUM.get());
                output.accept(CORE_PLUGIN_ADVANCED.get());
                output.accept(CREATIVE_SPIRIT_SLATE.get());
                output.accept(WEAPON_CONFIG_TABLE_ITEM.get());
                output.accept(SPELL_EDITING_TABLE_ITEM.get());
                output.accept(SPIRIT_HEIGHT_ADJUSTER.get());
                output.accept(SPIRIT_PEDESTAL_ITEM.get());
                output.accept(SPIRIT_DIFFUSER_ITEM.get());
                output.accept(SPIRIT_AGGREGATOR_ITEM.get());
                output.accept(ESSENCE_COPIER_ITEM.get());
                output.accept(SPIRIT_ESSENCE.get());
                output.accept(CALAMITY_ESSENCE.get());
                output.accept(ESSENCE_MAGAZINE.get());
                output.accept(SPIRIT_BEACON_ITEM.get());
                if (HAS_GOETY) output.accept(SPIRIT_ARCA_ITEM.get());
                if (HAS_APOTHEOSIS) output.accept(SPIRIT_BOOKSHELF_ITEM.get());
                output.accept(SPIRIT_INJECTOR_ITEM.get());
                output.accept(SPIRIT_SPRING_ITEM.get());
                output.accept(SPELL_EMITTER_ITEM.get());
                output.accept(SPELL_EMITTER_ADVANCED_ITEM.get());
                output.accept(SPELL_RELAY_ITEM.get());
                output.accept(SPELL_RELAY_MULTI_ITEM.get());
                output.accept(SPELL_AMPLIFIER.get());
                output.accept(SPIRIT_SOURCE_ITEM.get());
                output.accept(com.psionics.item.SpiritVeinBlockItem.stackOf(0, "灵脉（贫瘠）"));
                output.accept(com.psionics.item.SpiritVeinBlockItem.stackOf(1, "灵脉（普通）"));
                output.accept(com.psionics.item.SpiritVeinBlockItem.stackOf(2, "灵脉（充盈）"));
                // 帕秋莉手册联动：装了 Patchouli 才给指南书
                if (net.minecraftforge.fml.ModList.get().isLoaded("patchouli")) {
                    ItemStack guide = new ItemStack(ForgeRegistries.ITEMS.getValue(
                            new ResourceLocation("patchouli", "guide_book")));
                    guide.getOrCreateTag().putString("patchouli:book", "goldworks:guidebook");
                    output.accept(guide);
                }
            })
            .build());

    // ===== 方块实体 =====
    public static final RegistryObject<BlockEntityType<GoldCoinGeneratorBlockEntity>> GENERATOR_BE =
            BLOCK_ENTITIES.register("gold_coin_generator", () ->
                    BlockEntityType.Builder.of(GoldCoinGeneratorBlockEntity::new, GOLD_COIN_GENERATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldFurnaceBlockEntity>> FURNACE_BE =
            BLOCK_ENTITIES.register("gold_furnace", () ->
                    BlockEntityType.Builder.of(GoldFurnaceBlockEntity::new, GOLD_FURNACE.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldCoinMelterBlockEntity>> MELTER_BE =
            BLOCK_ENTITIES.register("gold_coin_melter", () ->
                    BlockEntityType.Builder.of(GoldCoinMelterBlockEntity::new, GOLD_COIN_MELTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldCoinMintBlockEntity>> MINT_BE =
            BLOCK_ENTITIES.register("gold_coin_mint", () ->
                    BlockEntityType.Builder.of(GoldCoinMintBlockEntity::new, GOLD_COIN_MINT.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldFluidTankBlockEntity>> TANK_BE =
            BLOCK_ENTITIES.register("fluid_tank", () ->
                    BlockEntityType.Builder.of(GoldFluidTankBlockEntity::new, FLUID_TANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldFluidPipeBlockEntity>> PIPE_BE =
            BLOCK_ENTITIES.register("fluid_pipe", () ->
                    BlockEntityType.Builder.of(GoldFluidPipeBlockEntity::new, FLUID_PIPE.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldPipeValveBlockEntity>> VALVE_BE =
            BLOCK_ENTITIES.register("pipe_valve", () ->
                    BlockEntityType.Builder.of(GoldPipeValveBlockEntity::new, PIPE_VALVE.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldPipeFilterBlockEntity>> FILTER_BE =
            BLOCK_ENTITIES.register("pipe_filter", () ->
                    BlockEntityType.Builder.of(GoldPipeFilterBlockEntity::new, PIPE_FILTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldPipeBoosterBlockEntity>> BOOSTER_BE =
            BLOCK_ENTITIES.register("pipe_booster", () ->
                    BlockEntityType.Builder.of(GoldPipeBoosterBlockEntity::new, PIPE_BOOSTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldItemPipeBlockEntity>> ITEM_PIPE_BE =
            BLOCK_ENTITIES.register("item_pipe", () ->
                    BlockEntityType.Builder.of(GoldItemPipeBlockEntity::new, ITEM_PIPE.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldPipeItemFilterBlockEntity>> ITEM_FILTER_BE =
            BLOCK_ENTITIES.register("pipe_item_filter", () ->
                    BlockEntityType.Builder.of(GoldPipeItemFilterBlockEntity::new, PIPE_ITEM_FILTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldPipeItemBoosterBlockEntity>> ITEM_BOOSTER_BE =
            BLOCK_ENTITIES.register("pipe_item_booster", () ->
                    BlockEntityType.Builder.of(GoldPipeItemBoosterBlockEntity::new, PIPE_ITEM_BOOSTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldVaultBlockEntity>> VAULT_BE =
            BLOCK_ENTITIES.register("gold_vault", () ->
                    BlockEntityType.Builder.of(GoldVaultBlockEntity::new, GOLD_VAULT.get()).build(null));
    public static final RegistryObject<BlockEntityType<GoldDrawerBlockEntity>> DRAWER_BE =
            BLOCK_ENTITIES.register("storage_drawer", () ->
                    BlockEntityType.Builder.of(GoldDrawerBlockEntity::new, STORAGE_DRAWER.get()).build(null));
    // 灵能粉碎机：两档共用一个方块实体类型
    public static final RegistryObject<BlockEntityType<SpiritCrusherBlockEntity>> SPIRIT_CRUSHER_BE =
            BLOCK_ENTITIES.register("spirit_crusher", () ->
                    BlockEntityType.Builder.of(SpiritCrusherBlockEntity::new,
                            SPIRIT_CRUSHER.get(), SPIRIT_CRUSHER_ADVANCED.get()).build(null));
    // 灵能催化机
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritCatalyzerBlockEntity>> SPIRIT_CATALYZER_BE =
            BLOCK_ENTITIES.register("spirit_catalyzer", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritCatalyzerBlockEntity::new,
                            SPIRIT_CATALYZER.get()).build(null));
    // 灵能还原机
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritRestorerBlockEntity>> SPIRIT_RESTORER_BE =
            BLOCK_ENTITIES.register("spirit_restorer", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritRestorerBlockEntity::new,
                            SPIRIT_RESTORER.get()).build(null));
    // 灵能固化机
    public static final RegistryObject<BlockEntityType<SpiritSolidifierBlockEntity>> SOLIDIFIER_BE =
            BLOCK_ENTITIES.register("spirit_solidifier", () ->
                    BlockEntityType.Builder.of(SpiritSolidifierBlockEntity::new, SPIRIT_SOLIDIFIER.get()).build(null));
    // 灵能台座
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritPedestalBlockEntity>> SPIRIT_PEDESTAL_BE =
            BLOCK_ENTITIES.register("spirit_pedestal", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritPedestalBlockEntity::new,
                            SPIRIT_PEDESTAL.get()).build(null));
    // 灵能汇聚器
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritAggregatorBlockEntity>> SPIRIT_AGGREGATOR_BE =
            BLOCK_ENTITIES.register("spirit_aggregator", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritAggregatorBlockEntity::new,
                            SPIRIT_AGGREGATOR.get()).build(null));
    // 精魄复制阵
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.EssenceCopierBlockEntity>> ESSENCE_COPIER_BE =
            BLOCK_ENTITIES.register("essence_copier", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.EssenceCopierBlockEntity::new,
                            ESSENCE_COPIER.get()).build(null));
    // 灵能信标
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritBeaconBlockEntity>> SPIRIT_BEACON_BE =
            BLOCK_ENTITIES.register("spirit_beacon", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritBeaconBlockEntity::new,
                            SPIRIT_BEACON.get()).build(null));
    // 药剂灌注器
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.PotionInfuserBlockEntity>> POTION_INFUSER_BE =
            BLOCK_ENTITIES.register("potion_infuser", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.PotionInfuserBlockEntity::new,
                            POTION_INFUSER.get()).build(null));
    // 灵能方舟（仅装了诡厄才注册）
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritArcaBlockEntity>> SPIRIT_ARCA_BE =
            GOETY_BLOCK_ENTITIES.register("spirit_arca", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritArcaBlockEntity::new,
                            SPIRIT_ARCA.get()).build(null));
    // 灵能书架（仅装了神化才注册）
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritBookshelfBlockEntity>> SPIRIT_BOOKSHELF_BE =
            APOTHEOSIS_BLOCK_ENTITIES.register("spirit_bookshelf", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritBookshelfBlockEntity::new,
                            SPIRIT_BOOKSHELF.get()).build(null));
    // 灵能聚合台
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritAggregationTableBlockEntity>> SPIRIT_AGGREGATION_BE =
            BLOCK_ENTITIES.register("spirit_aggregation_table", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritAggregationTableBlockEntity::new,
                            SPIRIT_AGGREGATION_TABLE.get()).build(null));
    // 武器配置台
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.WeaponConfigTableBlockEntity>> WEAPON_CONFIG_BE =
            BLOCK_ENTITIES.register("weapon_config_table", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.WeaponConfigTableBlockEntity::new,
                            WEAPON_CONFIG_TABLE.get()).build(null));
    // 术法编辑台
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpellEditingTableBlockEntity>> SPELL_EDITING_BE =
            BLOCK_ENTITIES.register("spell_editing_table", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpellEditingTableBlockEntity::new,
                            SPELL_EDITING_TABLE.get()).build(null));

    // ===== 界面菜单 =====
    public static final RegistryObject<MenuType<GoldCoinGeneratorMenu>> GENERATOR_MENU =
            MENUS.register("gold_coin_generator", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new GoldCoinGeneratorMenu(id, inv,
                            (GoldCoinGeneratorBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<GoldFurnaceMenu>> FURNACE_MENU =
            MENUS.register("gold_furnace", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new GoldFurnaceMenu(id, inv,
                            (GoldFurnaceBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<GoldCoinMelterMenu>> MELTER_MENU =
            MENUS.register("gold_coin_melter", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new GoldCoinMelterMenu(id, inv,
                            (GoldCoinMelterBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<GoldCoinMintMenu>> MINT_MENU =
            MENUS.register("gold_coin_mint", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new GoldCoinMintMenu(id, inv,
                            (GoldCoinMintBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<GoldFluidTankMenu>> TANK_MENU =
            MENUS.register("fluid_tank", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new GoldFluidTankMenu(id, inv,
                            (GoldFluidTankBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.SpiritCrusherMenu>> SPIRIT_CRUSHER_MENU =
            MENUS.register("spirit_crusher", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.SpiritCrusherMenu(id, inv,
                            (com.psionics.blockentity.SpiritCrusherBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.SpiritCatalyzerMenu>> SPIRIT_CATALYZER_MENU =
            MENUS.register("spirit_catalyzer", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.SpiritCatalyzerMenu(id, inv,
                            (com.psionics.blockentity.SpiritCatalyzerBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.SpiritRestorerMenu>> SPIRIT_RESTORER_MENU =
            MENUS.register("spirit_restorer", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.SpiritRestorerMenu(id, inv,
                            (com.psionics.blockentity.SpiritRestorerBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.SpiritSolidifierMenu>> SPIRIT_SOLIDIFIER_MENU =
            MENUS.register("spirit_solidifier", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.SpiritSolidifierMenu(id, inv,
                            (com.psionics.blockentity.SpiritSolidifierBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.WeaponConfigTableMenu>> WEAPON_CONFIG_MENU =
            MENUS.register("weapon_config_table", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.WeaponConfigTableMenu(id, inv,
                            (com.psionics.blockentity.WeaponConfigTableBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));
    public static final RegistryObject<MenuType<com.psionics.menu.SpellEditingTableMenu>> SPELL_EDITING_MENU =
            MENUS.register("spell_editing_table", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new com.psionics.menu.SpellEditingTableMenu(id, inv,
                            (com.psionics.blockentity.SpellEditingTableBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));

    // ===== 灵脉采集井 =====
    public static final RegistryObject<BlockEntityType<SpiritHarvesterBlockEntity>> HARVESTER_BE =
            BLOCK_ENTITIES.register("spirit_harvester_core", () ->
                    BlockEntityType.Builder.of(SpiritHarvesterBlockEntity::new, HARVESTER_CORE.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritDiffuserBlockEntity>> DIFFUSER_BE =
            BLOCK_ENTITIES.register("spirit_diffuser_core", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritDiffuserBlockEntity::new, SPIRIT_DIFFUSER.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritInjectorBlockEntity>> SPIRIT_INJECTOR_BE =
            BLOCK_ENTITIES.register("spirit_injector", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritInjectorBlockEntity::new, SPIRIT_INJECTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpringEmbryoBlockEntity>> SPRING_EMBRYO_BE =
            BLOCK_ENTITIES.register("spring_embryo", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpringEmbryoBlockEntity::new, SPRING_EMBRYO.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpiritSpringBlockEntity>> SPIRIT_SPRING_BE =
            BLOCK_ENTITIES.register("spirit_spring", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpiritSpringBlockEntity::new, SPIRIT_SPRING.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpellEmitterBlockEntity>> SPELL_EMITTER_BE =
            BLOCK_ENTITIES.register("spell_emitter", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpellEmitterBlockEntity::new, SPELL_EMITTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.AdvancedSpellEmitterBlockEntity>> SPELL_EMITTER_ADVANCED_BE =
            BLOCK_ENTITIES.register("spell_emitter_advanced", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.AdvancedSpellEmitterBlockEntity::new, SPELL_EMITTER_ADVANCED.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpellRelayBlockEntity>> SPELL_RELAY_BE =
            BLOCK_ENTITIES.register("spell_relay", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpellRelayBlockEntity::new, SPELL_RELAY.get()).build(null));
    public static final RegistryObject<BlockEntityType<com.psionics.blockentity.SpellRelayMultiBlockEntity>> SPELL_RELAY_MULTI_BE =
            BLOCK_ENTITIES.register("spell_relay_multi", () ->
                    BlockEntityType.Builder.of(com.psionics.blockentity.SpellRelayMultiBlockEntity::new, SPELL_RELAY_MULTI.get()).build(null));
    public static final RegistryObject<BlockEntityType<MachineFrameBlockEntity>> MACHINE_FRAME_BE =
            BLOCK_ENTITIES.register("machine_frame", () ->
                    BlockEntityType.Builder.of(MachineFrameBlockEntity::new, MACHINE_FRAME.get()).build(null));
    public static final RegistryObject<MenuType<SpiritHarvesterMenu>> HARVESTER_MENU =
            MENUS.register("spirit_harvester_core", () -> IForgeMenuType.create(
                    (id, inv, buf) -> new SpiritHarvesterMenu(id, inv,
                            (SpiritHarvesterBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()))));

    public GoldWorks() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        net.minecraftforge.fml.ModLoadingContext.get()
                .registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, GoldWorksConfig.SPEC);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        MOB_EFFECTS.register(bus);
        PARTICLE_TYPES.register(bus);
        ENTITIES.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        CREATIVE_TABS.register(bus);
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
        CHUNK_GENERATORS.register(bus);
        BIOME_SOURCES.register(bus);
        // 神化联动注册：没装神化时书架整套不存在
        if (HAS_APOTHEOSIS) {
            APOTHEOSIS_BLOCKS.register(bus);
            APOTHEOSIS_ITEMS.register(bus);
            APOTHEOSIS_BLOCK_ENTITIES.register(bus);
        }
        // 诡厄联动注册：没装诡厄时灵能方舟整套不存在
        if (HAS_GOETY) {
            GOETY_BLOCKS.register(bus);
            GOETY_ITEMS.register(bus);
            GOETY_BLOCK_ENTITIES.register(bus);
        }
        // 铁魔法联动注册：没装铁魔法时灵能魔药不存在
        if (HAS_IRONS_SPELLBOOKS) {
            IRONS_ITEMS.register(bus);
        }
        com.psionics.network.GoldWorksNetwork.register();
        // TerraBlender 群系区域注册：生灵之地 / 血灵之森接入主世界
        com.psionics.world.GoldWorksRegion.register();
    }
}

package com.psionics;

import com.psionics.client.GoldFluidPipeRenderer;
import com.psionics.client.WrenchModeStripRenderer;
import org.lwjgl.glfw.GLFW;
import com.psionics.screen.GoldCoinGeneratorScreen;
import com.psionics.screen.GoldCoinMelterScreen;
import com.psionics.screen.GoldCoinMintScreen;
import com.psionics.screen.GoldFluidTankScreen;
import com.psionics.screen.GoldFurnaceScreen;
import com.psionics.screen.SpiritHarvesterScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    // 术式轮盘按键：默认 R 键，手持术士发射器时呼出
    public static final KeyMapping SPELL_WHEEL_KEY = new KeyMapping(
            "key.goldworks.spell_wheel", GLFW.GLFW_KEY_R, "key.categories.goldworks");

    @SubscribeEvent
    public static void onRegisterKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(SPELL_WHEEL_KEY);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(GoldWorks.GENERATOR_MENU.get(), GoldCoinGeneratorScreen::new);
            MenuScreens.register(GoldWorks.FURNACE_MENU.get(), GoldFurnaceScreen::new);
            MenuScreens.register(GoldWorks.MELTER_MENU.get(), GoldCoinMelterScreen::new);
            MenuScreens.register(GoldWorks.MINT_MENU.get(), GoldCoinMintScreen::new);
            MenuScreens.register(GoldWorks.TANK_MENU.get(), GoldFluidTankScreen::new);
            MenuScreens.register(GoldWorks.HARVESTER_MENU.get(), SpiritHarvesterScreen::new);
            MenuScreens.register(GoldWorks.SPIRIT_CRUSHER_MENU.get(), com.psionics.screen.SpiritCrusherScreen::new);
            MenuScreens.register(GoldWorks.SPIRIT_CATALYZER_MENU.get(), com.psionics.screen.SpiritCatalyzerScreen::new);
            MenuScreens.register(GoldWorks.SPIRIT_SOLIDIFIER_MENU.get(), com.psionics.screen.SpiritSolidifierScreen::new);
            MenuScreens.register(GoldWorks.SPIRIT_RESTORER_MENU.get(), com.psionics.screen.SpiritRestorerScreen::new);
            MenuScreens.register(GoldWorks.WEAPON_CONFIG_MENU.get(), com.psionics.screen.WeaponConfigTableScreen::new);
            MenuScreens.register(GoldWorks.SPELL_EDITING_MENU.get(), com.psionics.screen.SpellEditingTableScreen::new);
            // 管道模式指示渲染器（Mek 风格连接头），流体管道与物品管道共用
            BlockEntityRenderers.register(GoldWorks.PIPE_BE.get(), GoldFluidPipeRenderer::new);
            BlockEntityRenderers.register(GoldWorks.ITEM_PIPE_BE.get(), GoldFluidPipeRenderer::new);
            // 机器面模式条带渲染器（Mek 风格：手持扳手时显示每个面的模式色条）
            BlockEntityRenderers.register(GoldWorks.GENERATOR_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.FURNACE_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.MELTER_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.MINT_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.TANK_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.SPIRIT_CRUSHER_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.SPIRIT_CATALYZER_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.SOLIDIFIER_BE.get(), WrenchModeStripRenderer::new);
            BlockEntityRenderers.register(GoldWorks.SPIRIT_RESTORER_BE.get(), WrenchModeStripRenderer::new);
            // 存储抽屉正面：物品 + 存量数字
            BlockEntityRenderers.register(GoldWorks.DRAWER_BE.get(), com.psionics.client.GoldDrawerRenderer::new);
            // 灵能扩散核心：旋转的能量核心与光环
            BlockEntityRenderers.register(GoldWorks.DIFFUSER_BE.get(), com.psionics.client.SpiritDiffuserRenderer::new);
            // 灵能台座：顶面上的灵能石板
            BlockEntityRenderers.register(GoldWorks.SPIRIT_PEDESTAL_BE.get(), com.psionics.client.SpiritPedestalRenderer::new);
            // 灵能聚合台：台面上悬浮的核心材料
            BlockEntityRenderers.register(GoldWorks.SPIRIT_AGGREGATION_BE.get(), com.psionics.client.SpiritAggregationRenderer::new);
            // 术式发射器：整体旋转的魔力发射器风格模型
            BlockEntityRenderers.register(GoldWorks.SPELL_EMITTER_BE.get(), com.psionics.client.SpellEmitterRenderer::new);
            // 高级术式发射器：同款渲染器
            BlockEntityRenderers.register(GoldWorks.SPELL_EMITTER_ADVANCED_BE.get(), com.psionics.client.SpellEmitterRenderer::new);
            // 创造术士发射器：能量条染色与普通枪一致
            net.minecraft.client.Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> tintIndex == 0
                            ? com.psionics.item.SpiritGunItem.getColorRgb(stack) : -1,
                    GoldWorks.CREATIVE_SPIRIT_GUN.get());
            // 灵能弹：渲染为术式核心物品
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_BULLET.get(),
                    net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
            // 灵纹守卫：石像风格模型
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_GUARDIAN.get(),
                    com.psionics.client.SpiritGuardianRenderer::new);
            // 血灵之森怪物
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.BLOOD_VINE_CORPSE.get(),
                    com.psionics.client.BloodVineCorpseRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.BLOOD_BONE_ARCHER.get(),
                    com.psionics.client.BloodBoneArcherRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.BLOOD_WISP.get(),
                    com.psionics.client.BloodWispRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.BLOOD_FOREST_MATRIARCH.get(),
                    com.psionics.client.BloodForestMatriarchRenderer::new);
            // 生灵之地生物
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_DEER.get(),
                    com.psionics.client.SpiritDeerRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_BUTTERFLY.get(),
                    com.psionics.client.SpiritButterflyRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_WARDEN.get(),
                    com.psionics.client.SpiritWardenRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.SPIRIT_ARCHER.get(),
                    com.psionics.client.SpiritArcherRenderer::new);
            net.minecraft.client.renderer.entity.EntityRenderers.register(GoldWorks.ANCIENT_TREE_SPIRIT.get(),
                    com.psionics.client.AncientTreeSpiritRenderer::new);
            // 地面粉末层：贴图带透明斑点，用镂空渲染
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(GoldWorks.SPIRIT_DUST_GROUND.get(),
                    net.minecraft.client.renderer.RenderType.cutout());
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(GoldWorks.ASH_GROUND.get(),
                    net.minecraft.client.renderer.RenderType.cutout());
            // 涌泉原胚：十字模型贴图带透明区域，用镂空渲染（否则透明部分发黑）
            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(GoldWorks.SPRING_EMBRYO.get(),
                    net.minecraft.client.renderer.RenderType.cutout());
            // 灵能枪能量条染色：tintindex 0 的面按枪 NBT 的染色值着色
            net.minecraft.client.Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> tintIndex == 0
                            ? com.psionics.item.SpiritGunItem.getColorRgb(stack) : -1,
                    GoldWorks.SPIRIT_GUN.get());
            // 术式弹染色：tintindex 0 按 NBT 术式着色
            net.minecraft.client.Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> tintIndex == 0
                            ? com.psionics.item.SpellRoundItem.spellColor(com.psionics.item.SpellRoundItem.getSpell(stack)) : -1,
                    GoldWorks.SPELL_ROUND.get());
        });
    }

    // 灵气粒子：把 spirit_mote 粒子类型绑定到半透明蓝色光点的渲染实现
    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(GoldWorks.SPIRIT_MOTE.get(), com.psionics.particle.SpiritMoteParticle.Provider::new);
        // 灵能光束粒子：加色发光渲染，颜色跟枪的染色走
        event.registerSpriteSet(GoldWorks.SPIRIT_BEAM.get(), com.psionics.particle.SpiritBeamParticle.Provider::new);
    }

    // 灵能扩散核心的悬浮核心立方体：注册为独立模型，供渲染器走标准方块渲染路径
    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(new ResourceLocation(GoldWorks.MODID, "block/spirit_diffuser_orb"));
    }

    // 灵纹守卫模型层
    @SubscribeEvent
    public static void registerLayerDefinitions(net.minecraftforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.psionics.client.SpiritGuardianModel.LAYER,
                com.psionics.client.SpiritGuardianModel::createLayer);
        // 血灵之森怪物模型层
        event.registerLayerDefinition(com.psionics.client.BloodVineCorpseModel.LAYER,
                com.psionics.client.BloodVineCorpseModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.BloodBoneArcherModel.LAYER,
                com.psionics.client.BloodBoneArcherModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.BloodWispModel.LAYER,
                com.psionics.client.BloodWispModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.BloodForestMatriarchModel.LAYER,
                com.psionics.client.BloodForestMatriarchModel::createLayer);
        // 生灵之地生物模型层
        event.registerLayerDefinition(com.psionics.client.SpiritDeerModel.LAYER,
                com.psionics.client.SpiritDeerModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.SpiritButterflyModel.LAYER,
                com.psionics.client.SpiritButterflyModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.SpiritWardenModel.LAYER,
                com.psionics.client.SpiritWardenModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.SpiritArcherModel.LAYER,
                com.psionics.client.SpiritArcherModel::createLayer);
        event.registerLayerDefinition(com.psionics.client.AncientTreeSpiritModel.LAYER,
                com.psionics.client.AncientTreeSpiritModel::createLayer);
    }
}

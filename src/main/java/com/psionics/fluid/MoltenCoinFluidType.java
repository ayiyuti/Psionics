package com.psionics.fluid;

import com.psionics.GoldWorks;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * 液态钱币的流体类型。
 * 关键：必须通过 initializeClient 挂上 IClientFluidTypeExtensions 提供静止/流动贴图，
 * 否则渲染时取到 null 贴图会直接崩溃（Tesselating liquid in world / Jade 悬浮提示崩溃）。
 * 注意：Forge 明确要求渲染属性不能由 FluidType 自身实现，必须用单独对象。
 */
public class MoltenCoinFluidType extends FluidType {

    public MoltenCoinFluidType(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new MoltenCoinRenderProperties());
    }

    /** 渲染属性：提供贴图和颜色，供世界渲染和 Jade 等提示模组使用 */
    public static class MoltenCoinRenderProperties implements IClientFluidTypeExtensions {

        private static final ResourceLocation STILL =
                new ResourceLocation(GoldWorks.MODID, "block/molten_coin");
        private static final ResourceLocation FLOW =
                new ResourceLocation(GoldWorks.MODID, "block/molten_coin_flow");

        @Override
        @OnlyIn(Dist.CLIENT)
        public ResourceLocation getStillTexture() {
            return STILL;
        }

        @Override
        @OnlyIn(Dist.CLIENT)
        public ResourceLocation getFlowingTexture() {
            return FLOW;
        }

        @Override
        @OnlyIn(Dist.CLIENT)
        public ResourceLocation getOverlayTexture() {
            // 无覆盖层贴图，返回 null 表示不渲染覆盖层（原版水才有）
            return null;
        }

        @Override
        @OnlyIn(Dist.CLIENT)
        public int getTintColor(FluidStack stack) {
            return 0xFFFFFFFF;
        }
    }
}

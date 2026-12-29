package com.psionics.recipe;

import com.psionics.item.TranscriptionSlateItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * 抄录合成：抄录石板（带术式图）+ 空术式弹 → 已编译术式弹。
 * 石板上的 SpellGraph 原样写进产物；石板本身不消耗（由物品类返回剩余物）。
 */
public class TranscribeRecipe extends ShapelessRecipe {

    public TranscribeRecipe(ResourceLocation id, String group, ItemStack result,
                            net.minecraft.core.NonNullList<net.minecraft.world.item.crafting.Ingredient> ingredients) {
        super(id, group, net.minecraft.world.item.crafting.CraftingBookCategory.MISC, result, ingredients);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return com.psionics.GoldWorks.TRANSCRIBE_SERIALIZER.get();
    }

    /** 产物 = 占位术式弹 + 石板上抄录的术式图 */
    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        ItemStack product = super.assemble(container, registryAccess);
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getItem() instanceof TranscriptionSlateItem) {
                var tag = stack.getTag();
                if (tag != null && tag.contains("SpellGraph")) {
                    CompoundTag graph = tag.getCompound("SpellGraph").copy();
                    product.getOrCreateTag().put("SpellGraph", graph);
                    // 兼容旧显示：首效果写进 "Spell"
                    var graphObj = com.psionics.spell.SpellGraph.load(graph);
                    var order = graphObj.executionOrder();
                    if (!order.isEmpty()) {
                        product.getOrCreateTag().putString("Spell", order.get(0).id);
                    }
                }
                break;
            }
        }
        return product;
    }

    /** 只有石板真的抄到了术式才允许合成 */
    @Override
    public boolean matches(CraftingContainer container, net.minecraft.world.level.Level level) {
        if (!super.matches(container, level)) return false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getItem() instanceof TranscriptionSlateItem) {
                var tag = stack.getTag();
                return tag != null && tag.contains("SpellGraph");
            }
        }
        return false;
    }

    /** 序列化器：JSON/网络字段与原版无序配方一致，直接借原版解析器读基础字段 */
    public static class Serializer implements RecipeSerializer<TranscribeRecipe> {

        private final ShapelessRecipe.Serializer fallback = new ShapelessRecipe.Serializer();

        @Override
        public TranscribeRecipe fromJson(ResourceLocation id, com.google.gson.JsonObject json) {
            ShapelessRecipe base = fallback.fromJson(id, json);
            return new TranscribeRecipe(id, base.getGroup(), base.getResultItem(RegistryAccess.EMPTY),
                    base.getIngredients());
        }

        @Override
        public TranscribeRecipe fromNetwork(ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
            ShapelessRecipe base = fallback.fromNetwork(id, buf);
            return new TranscribeRecipe(id, base.getGroup(), base.getResultItem(RegistryAccess.EMPTY),
                    base.getIngredients());
        }

        @Override
        public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, TranscribeRecipe recipe) {
            fallback.toNetwork(buf, recipe);
        }
    }
}

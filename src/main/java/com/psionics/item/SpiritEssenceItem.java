package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 精魄：灵系生物死后留下的灵之结晶。
 * NBT 里记着它来自哪种生物（"entity" = 实体 id），
 * 放进精魄复制阵当模板，用灵能球术式充能就能复制出更多。
 */
public class SpiritEssenceItem extends Item {

    private static final String ENTITY_KEY = "entity";

    public SpiritEssenceItem(Properties props) {
        super(props);
    }

    /** 把生物 id 写进精魄（掉落时调用） */
    public static ItemStack withEntity(EntityType<?> type) {
        ItemStack stack = new ItemStack(com.psionics.GoldWorks.SPIRIT_ESSENCE.get());
        stack.getOrCreateTag().putString(ENTITY_KEY, EntityType.getKey(type).toString());
        return stack;
    }

    /** 读取精魄记录的生物 id，没有则返回 null */
    @Nullable
    public static String getEntityId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(ENTITY_KEY) ? tag.getString(ENTITY_KEY) : null;
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = getEntityId(stack);
        if (id != null) {
            ResourceLocation rl = new ResourceLocation(id);
            EntityType<?> type = EntityType.byString(id).orElse(null);
            if (type != null) {
                return Component.translatable("item.goldworks.spirit_essence.named",
                        type.getDescription());
            }
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.goldworks.spirit_essence.desc1")
                .withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("item.goldworks.spirit_essence.desc2")
                .withStyle(ChatFormatting.GRAY));
    }
}

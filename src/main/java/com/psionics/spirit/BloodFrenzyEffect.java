package com.psionics.spirit;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 血灵狂化：血灵之森对 Goety 仆从的专属加成，全属性翻倍。
 * 属性修饰符由原版效果系统自动管理：生效时挂上、过期自动卸下、
 * 重登/重载后自动重挂（LivingEntity.effectsDirty 机制），不需要手动清理。
 * 时长刷新与生命值补偿见 BloodForestMinionBuff。
 */
public class BloodFrenzyEffect extends MobEffect {

    public BloodFrenzyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC41E3A);
        // MULTIPLY_TOTAL 1.0 = 在原有基础上翻倍
        addAttributeModifier(Attributes.MAX_HEALTH, "7c3f2a91-8b4d-4e6f-9a1b-2d5e7f0c3a48",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, "8d4e3ba2-9c5e-4f70-ab2c-3e6f801d4b59",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ARMOR, "9e5f4cb3-ad6f-4081-bc3d-4f70912e5c6a",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "af605dc4-be70-4192-cd4e-5081a23f6d7b",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "b0716ed5-cf81-42a3-de5f-6192b3407e8c",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, "c1827fe6-d092-53b4-ef60-72a3c4518f9d",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_KNOCKBACK, "d29380f7-e1a3-64c5-fa71-83b4d56290ae",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, "e3a49108-f2b4-75d6-ab82-94c5e673a1bf",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.FOLLOW_RANGE, "f4b5a219-a3c5-86e7-bc93-a5d6f784b2ca",
                1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}

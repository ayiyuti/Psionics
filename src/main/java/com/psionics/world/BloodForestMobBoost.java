package com.psionics.world;

import com.psionics.GoldWorks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 血灵之森群系加成：敌对生物进入该群系时，生命值与攻击力在原有基础上翻倍。
 * 只在首次进入时生效一次，用实体持久标记防止区块重载后重复翻倍。
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID)
public class BloodForestMobBoost {
    private static final String BOOST_FLAG = "goldworks_blood_boost";

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Enemy enemy)) return;
        if (!(event.getEntity() instanceof LivingEntity mob)) return;
        if (mob.getPersistentData().getBoolean(BOOST_FLAG)) return;
        // Goety 仆从黑名单：不吃一刀切翻倍，走独立的血灵狂化加成（BloodForestMinionBuff）
        if (com.psionics.compat.GoetyMinionCompat.isMinion(event.getEntity())) return;
        if (!event.getLevel().getBiome(mob.blockPosition()).is(GoldWorksRegion.BLOOD_SPIRIT_FOREST)) return;

        mob.getPersistentData().putBoolean(BOOST_FLAG, true);

        AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(maxHealth.getBaseValue() * 2);
            mob.setHealth((float) maxHealth.getBaseValue());
        }
        AttributeInstance attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(attack.getBaseValue() * 2);
        }
    }
}

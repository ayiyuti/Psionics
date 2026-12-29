package com.psionics.spirit;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritCreature;
import com.psionics.item.SpiritEssenceItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/**
 * 精魄掉落：灵系生物（SpiritCreature）死亡时留下精魄。
 * 基础概率 25%，每级抢夺 +5%；精魄 NBT 记着生物种类，供复制阵复制。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpiritEssenceDrops {

    private static final Random RAND = new Random();

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (!(entity instanceof SpiritCreature)) return;

        // 灵灾怪：必掉一张灵灾精魄（普通精魄照常按概率掉）
        if (entity.getPersistentData().getBoolean(SpiritCalamity.CALAMITY_TAG)) {
            event.getDrops().add(new ItemEntity(entity.level(),
                    entity.getX(), entity.getY() + 0.5, entity.getZ(),
                    new ItemStack(com.psionics.GoldWorks.CALAMITY_ESSENCE.get(), 1)));
        }

        float chance = 0.25F + 0.05F * event.getLootingLevel();
        if (RAND.nextFloat() < chance) {
            event.getDrops().add(new ItemEntity(entity.level(),
                    entity.getX(), entity.getY() + 0.5, entity.getZ(),
                    SpiritEssenceItem.withEntity(entity.getType())));
        }
    }
}

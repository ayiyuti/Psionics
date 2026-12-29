package com.psionics.world;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritGuardianEntity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class SpiritWorldEvents {
    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(GoldWorks.SPIRIT_GUARDIAN.get(), SpiritGuardianEntity.createAttributes().build());
        // 血灵之森怪物
        event.put(GoldWorks.BLOOD_VINE_CORPSE.get(), com.psionics.entity.BloodVineCorpseEntity.createAttributes().build());
        event.put(GoldWorks.BLOOD_BONE_ARCHER.get(), com.psionics.entity.BloodBoneArcherEntity.createAttributes().build());
        event.put(GoldWorks.BLOOD_WISP.get(), com.psionics.entity.BloodWispEntity.createAttributes().build());
        event.put(GoldWorks.BLOOD_FOREST_MATRIARCH.get(), com.psionics.entity.BloodForestMatriarchEntity.createAttributes().build());
        // 生灵之地生物
        event.put(GoldWorks.SPIRIT_DEER.get(), com.psionics.entity.SpiritDeerEntity.createAttributes().build());
        event.put(GoldWorks.SPIRIT_BUTTERFLY.get(), com.psionics.entity.SpiritButterflyEntity.createAttributes().build());
        event.put(GoldWorks.SPIRIT_WARDEN.get(), com.psionics.entity.SpiritWardenEntity.createAttributes().build());
        event.put(GoldWorks.SPIRIT_ARCHER.get(), com.psionics.entity.SpiritArcherEntity.createAttributes().build());
        event.put(GoldWorks.ANCIENT_TREE_SPIRIT.get(), com.psionics.entity.AncientTreeSpiritEntity.createAttributes().build());
    }
}

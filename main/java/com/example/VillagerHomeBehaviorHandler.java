package com.example;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VillagerHomeBehaviorHandler {

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) return;
        if (!(villager.level() instanceof ServerLevel level)) return;

        var data = villager.getPersistentData();

        // Only villagers we’ve “homed”
        if (!data.contains(VillagerPregnancyHandler.TAG_V_HOME_X)) return;

        // Run once per second to keep it smooth and light
        if (villager.tickCount % 20 != 0) return;

        BlockPos home = new BlockPos(
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_X),
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_Y),
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_Z)
        );

        // Keep them restricted to home radius (like a leash zone)
        long time = level.getDayTime() % 24000;

// Evening + night → allow villager AI to go home/sleep
// (start earlier so we don't fight bedtime pathing)
        if (time >= 11000 && time <= 23500) {
            villager.clearRestriction();
            villager.getNavigation().stop();
            return;
        }


// Daytime → stay near home
        villager.restrictTo(home, 16);

        double dist = villager.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        if (dist > 18 * 18) {
            villager.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.1);
        }

    }
}

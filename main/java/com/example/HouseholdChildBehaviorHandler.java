package com.example;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class HouseholdChildBehaviorHandler {

    @SubscribeEvent
    public static void onVillagerTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) return;
        if (!(villager.level() instanceof ServerLevel level)) return;

        var data = villager.getPersistentData();

        // Only household children
        if (!data.getBoolean(VillagerPregnancyHandler.TAG_CHILD)) return;

        // Run once per second (smooth + low lag)
        if (villager.tickCount % 20 != 0) return;

        // Evening/night: do NOT interfere with vanilla sleep/POI logic
        long time = level.getDayTime() % 24000L;
        if (time >= 11000 && time <= 23500) {
            villager.clearRestriction();
            return;
        }

        // Daytime: keep child near home
        if (!data.contains(VillagerPregnancyHandler.TAG_V_HOME_X)) return;

        BlockPos home = new BlockPos(
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_X),
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_Y),
                data.getInt(VillagerPregnancyHandler.TAG_V_HOME_Z)
        );

        villager.restrictTo(home, 14);

        // If guardian player is nearby, sometimes walk toward them (adorable + subtle)
        if (data.hasUUID(VillagerPregnancyHandler.TAG_GUARDIAN)) {
            UUID id = data.getUUID(VillagerPregnancyHandler.TAG_GUARDIAN);
            Player guardian = level.getPlayerByUUID(id);

            if (guardian != null) {
                double d = villager.distanceTo(guardian);

                // If too far, don't chase across the world
                if (d <= 18 && d > 3) {
                    villager.getNavigation().moveTo(guardian, 1.0);
                } else if (d <= 3) {
                    villager.getNavigation().stop();

                    // Tiny hearts sometimes (not spam)
                    if (villager.tickCount % 120 == 0) {
                        level.sendParticles(
                                ParticleTypes.HEART,
                                villager.getX(), villager.getY() + 1.0, villager.getZ(),
                                2, 0.2, 0.2, 0.2, 0.01
                        );
                    }
                }

                return;
            }
        }

        // If no guardian nearby, stay home (wander back if needed)
        double distHome = villager.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        if (distHome > 16 * 16) {
            villager.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
        }
    }
}

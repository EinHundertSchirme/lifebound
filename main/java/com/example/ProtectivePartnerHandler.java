package com.example;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ProtectivePartnerHandler {

    private static final String TAG_ROLE = "HouseholdRole";
    private static final String TAG_LAST_PROTECT_TICK = "LastProtectTick";

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        // small cooldown so it doesn't spam when you get hit multiple times
        long now = level.getGameTime();

        // find partner villagers near player
        List<Villager> nearby = level.getEntitiesOfClass(
                Villager.class,
                player.getBoundingBox().inflate(16)
        );

        for (Villager v : nearby) {
            var data = v.getPersistentData();
            if (!"partner".equals(data.getString(TAG_ROLE))) continue;

            long last = data.getLong(TAG_LAST_PROTECT_TICK);
            if (now - last < 80) continue; // 4 seconds cooldown per villager

            data.putLong(TAG_LAST_PROTECT_TICK, now);

            // Rush to player
            v.getNavigation().moveTo(player, 1.35);

            // Cute feedback
            level.sendParticles(
                    ParticleTypes.HEART,
                    v.getX(), v.getY() + 1.0, v.getZ(),
                    4, 0.3, 0.3, 0.3, 0.02
            );

            // Optional: a subtle extra particle
            level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    v.getX(), v.getY() + 1.0, v.getZ(),
                    3, 0.25, 0.25, 0.25, 0.01
            );
        }
    }
}

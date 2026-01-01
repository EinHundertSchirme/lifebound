package com.example;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VillagerPregnancyHandler {

    public static final String TAG_V_PREGNANT = "V_Pregnant";
    public static final String TAG_V_TICKS = "V_PregTicks";
    public static final String TAG_V_HOME_X = "V_HomeX";
    public static final String TAG_V_HOME_Y = "V_HomeY";
    public static final String TAG_V_HOME_Z = "V_HomeZ";
    public static final String TAG_GUARDIAN = "HouseholdGuardian";
    public static final String TAG_CHILD = "HouseholdChild";


    private static final Set<UUID> PREG_VILLAGERS = ConcurrentHashMap.newKeySet();

    /** Call when bonding_extract is used on a villager */
    public static boolean startVillagerPregnancy(Villager villager, Player player, int ticks, BlockPos home) {
        if (!(villager.level() instanceof ServerLevel sl)) return false;

        var data = villager.getPersistentData();
        if (data.getBoolean(TAG_V_PREGNANT)) return false;

        data.putBoolean(TAG_V_PREGNANT, true);
        data.putInt(TAG_V_TICKS, ticks);

        data.putInt(TAG_V_HOME_X, home.getX());
        data.putInt(TAG_V_HOME_Y, home.getY());
        data.putInt(TAG_V_HOME_Z, home.getZ());
        data.putUUID(TAG_GUARDIAN, player.getUUID());


        PREG_VILLAGERS.add(villager.getUUID());

        // Start hearts
        sl.sendParticles(ParticleTypes.HEART,
                villager.getX(), villager.getY() + 1.0, villager.getZ(),
                8, 0.45, 0.45, 0.45, 0.02);

        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        // Run once per second (lightweight)
        var server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;

        for (ServerLevel level : server.getAllLevels()) {
            processLevel(level);
        }
    }

    private static void processLevel(ServerLevel level) {
        if (PREG_VILLAGERS.isEmpty()) return;

        UUID[] ids = PREG_VILLAGERS.toArray(new UUID[0]);
        for (UUID id : ids) {
            Entity e = level.getEntity(id);
            if (!(e instanceof Villager villager)) continue;

            var data = villager.getPersistentData();
            if (!data.getBoolean(TAG_V_PREGNANT)) {
                PREG_VILLAGERS.remove(id);
                continue;
            }

            int left = data.getInt(TAG_V_TICKS);
            left -= 20; // once per second
            data.putInt(TAG_V_TICKS, left);

            // Occasional hearts while pregnant (every 10 seconds)
            if (left > 0 && left % 200 == 0) {
                level.sendParticles(ParticleTypes.HEART,
                        villager.getX(), villager.getY() + 1.0, villager.getZ(),
                        3, 0.25, 0.25, 0.25, 0.01);
            }

            if (left <= 0) {
                spawnBabyVillager(level, villager);

                data.putBoolean(TAG_V_PREGNANT, false);
                data.putInt(TAG_V_TICKS, 0);
                PREG_VILLAGERS.remove(id);
            }
        }
    }

    private static void spawnBabyVillager(ServerLevel level, Villager parent) {
        Entity created = parent.getType().create(level);
        if (!(created instanceof Villager baby)) return;

        baby.setAge(-24000); // baby villager
        baby.moveTo(parent.getX() + 0.5, parent.getY(), parent.getZ() + 0.5,
                parent.getYRot(), parent.getXRot());
// Inherit household info for the child
        var parentData = parent.getPersistentData();
        var babyData = baby.getPersistentData();

        babyData.putBoolean(TAG_CHILD, true);

        if (parentData.hasUUID(TAG_GUARDIAN)) {
            babyData.putUUID(TAG_GUARDIAN, parentData.getUUID(TAG_GUARDIAN));
        }

// Copy home coords
        babyData.putInt(TAG_V_HOME_X, parentData.getInt(TAG_V_HOME_X));
        babyData.putInt(TAG_V_HOME_Y, parentData.getInt(TAG_V_HOME_Y));
        babyData.putInt(TAG_V_HOME_Z, parentData.getInt(TAG_V_HOME_Z));

        level.addFreshEntity(baby);

        // Birth hearts
        level.sendParticles(ParticleTypes.HEART,
                parent.getX(), parent.getY() + 1.0, parent.getZ(),
                12, 0.5, 0.5, 0.5, 0.02);
    }
}

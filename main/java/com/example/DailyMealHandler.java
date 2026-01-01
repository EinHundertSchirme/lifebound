package com.example;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DailyMealHandler {

    private static final String TAG_ROLE = "HouseholdRole";
    private static final String TAG_CARE = "CarePoints";
    private static final String TAG_LAST_MEAL_DAY = "LastMealDay";
    private static final String TAG_LAST_GIFT_DAY = "LastGiftDay";

    private static final Random RNG = new Random();

    private static boolean FOOD_CACHE_READY = false;
    private static final ArrayList<Item> FANCY_FOODS = new ArrayList<>();  // nutrition >= 5
    private static final ArrayList<Item> NORMAL_FOODS = new ArrayList<>(); // nutrition 3-4
    private static final ArrayList<Item> BAD_FOODS = new ArrayList<>();    // nutrition 1-2

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        var server = event.getServer();

        // run once every 5 seconds (lightweight)
        if (server.getTickCount() % 100 != 0) return;

        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                processNearbyPartnerVillagers(level, player);
            }
        }
    }

    private static void processNearbyPartnerVillagers(ServerLevel level, ServerPlayer player) {
        ensureFoodCacheBuilt();

        // Only care about villagers near the player (responsibility vibe + avoids scanning whole world)
        AABB box = player.getBoundingBox().inflate(16);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);
        if (villagers.isEmpty()) return;

        long day = level.getDayTime() / 24000L;

        for (Villager v : villagers) {
            var data = v.getPersistentData();
            if (!"partner".equals(data.getString(TAG_ROLE))) continue;

            // ---- Neglect decay (gentle) ----
            long lastGift = data.getLong(TAG_LAST_GIFT_DAY);
            long daysSinceGift = day - lastGift;

            if (daysSinceGift >= 2) {
                int care = data.getInt(TAG_CARE);
                int decay = (int) Math.min(daysSinceGift - 1, 5); // cap decay per check
                if (care > 0) {
                    data.putInt(TAG_CARE, Math.max(0, care - decay));
                }
                // prevent repeated decay in the same day window
                data.putLong(TAG_LAST_GIFT_DAY, day - 1);
            }

            // ---- Once-per-day meal ----
            long lastMeal = data.getLong(TAG_LAST_MEAL_DAY);
            if (lastMeal == day) continue;

            int care = data.getInt(TAG_CARE);

            ItemStack meal = pickMealByCare(care);
            if (meal.isEmpty()) {
                // very low care: no meal today
                level.sendParticles(
                        ParticleTypes.SMOKE,
                        v.getX(), v.getY() + 1.0, v.getZ(),
                        2, 0.2, 0.2, 0.2, 0.0
                );
                data.putLong(TAG_LAST_MEAL_DAY, day);
                continue;
            }

            giveToPlayerOrDrop(level, player, v, meal);

            // happy feedback
            level.sendParticles(
                    ParticleTypes.HEART,
                    v.getX(), v.getY() + 1.0, v.getZ(),
                    4, 0.3, 0.3, 0.3, 0.02
            );
            level.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    v.getX(), v.getY() + 1.0, v.getZ(),
                    6, 0.35, 0.35, 0.35, 0.02
            );

            data.putLong(TAG_LAST_MEAL_DAY, day);
        }
    }

    private static void ensureFoodCacheBuilt() {
        if (FOOD_CACHE_READY) return;

        for (Item item : BuiltInRegistries.ITEM) {
            FoodProperties food = item.getFoodProperties();
            if (food == null) continue;

            int nutrition = food.getNutrition();
            if (nutrition <= 0) continue;

            // Your rules:
            // Fancy: 5+
            // Normal: 3-4
            // Bad: 1-2
            if (nutrition >= 5) {
                FANCY_FOODS.add(item);
            } else if (nutrition >= 3 && nutrition <= 4) {
                NORMAL_FOODS.add(item);
            } else if (nutrition >= 1 && nutrition <= 2) {
                BAD_FOODS.add(item);
            }
        }

        // Shuffle once so random picks feel less repetitive
        Collections.shuffle(FANCY_FOODS, RNG);
        Collections.shuffle(NORMAL_FOODS, RNG);
        Collections.shuffle(BAD_FOODS, RNG);

        FOOD_CACHE_READY = true;
    }

    private static ItemStack pickMealByCare(int care) {
        if (care >= 20) {
            return pickRandomFrom(FANCY_FOODS);
        }
        if (care >= 10) {
            return pickRandomFrom(NORMAL_FOODS);
        }
        if (care >= 3) {
            return pickRandomFrom(BAD_FOODS);
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack pickRandomFrom(ArrayList<Item> list) {
        if (list.isEmpty()) return ItemStack.EMPTY;
        Item chosen = list.get(RNG.nextInt(list.size()));
        return new ItemStack(chosen);
    }

    private static void giveToPlayerOrDrop(ServerLevel level, ServerPlayer player, Villager villager, ItemStack stack) {
        boolean added = player.getInventory().add(stack.copy());
        if (!added) {
            ItemEntity drop = new ItemEntity(level, villager.getX(), villager.getY() + 1.0, villager.getZ(), stack.copy());
            level.addFreshEntity(drop);
        }
    }
}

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
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PartnerChatHandler {

    private static final String TAG_ROLE = "HouseholdRole";
    private static final String TAG_GUARDIAN = VillagerPregnancyHandler.TAG_GUARDIAN; // you already added this earlier

    private static final String P_TAG_WARNED = "PartnerWarnedFar";
    private static final String P_TAG_PARTNER = "PartnerUUID";

    private static final Random RNG = new Random();

    // BU NASIL CALISIYOR BILMIOM AMA OLMAZSA OLMUYOR
    private static boolean COURSE_READY = false;
    private static final ArrayList<Item> FULL_COURSE = new ArrayList<>();

    private static void ensureCourseCache() {
        if (COURSE_READY) return;

        for (Item item : BuiltInRegistries.ITEM) {
            FoodProperties food = item.getFoodProperties();
            if (food == null) continue;

            int nutrition = food.getNutrition();
            if (nutrition >= 8 && nutrition <= 12) {
                FULL_COURSE.add(item);
            }
        }

        COURSE_READY = true;
    }

    // ---------------------------
    // 1) Chat phrases
    // ---------------------------
    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!(player.level() instanceof ServerLevel level)) return;

        String msg = event.getMessage().getString().trim();

        // Exact phrases (case-insensitive). You can add more later.
        if (equalsIgnoreCase(msg, "Supper time?")) {
            Villager partner = findPartner(level, player, 16);
            if (partner == null) return;

            ensureCourseCache();

            ItemStack meal = pickFullCourseMeal();
            giveToPlayerOrDrop(level, player, partner, meal);

            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    partner.getX(), partner.getY() + 1.0, partner.getZ(),
                    8, 0.35, 0.35, 0.35, 0.02);

            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal(partner.getName().getString() + ": Coming right up."),
                    false
            );

            // prevent message from broadcasting to chat
            event.setCanceled(true);
            return;
        }

        if (equalsIgnoreCase(msg, "Cuddles?")) {
            Villager partner = findPartner(level, player, 16);
            if (partner == null) return;

            // walk very close
            partner.getNavigation().moveTo(player, 1.25);

            level.sendParticles(ParticleTypes.HEART,
                    partner.getX(), partner.getY() + 1.0, partner.getZ(),
                    10, 0.4, 0.4, 0.4, 0.02);

            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal(partner.getName().getString() + ": ..."),
                    false
            );

            event.setCanceled(true);
        }
    }

    private static boolean equalsIgnoreCase(String a, String b) {
        return a.equalsIgnoreCase(b);
    }

    private static ItemStack pickFullCourseMeal() {
        if (FULL_COURSE.isEmpty()) {
            // fallback if no modded foods matched
            return new ItemStack(net.minecraft.world.item.Items.COOKED_BEEF);
        }
        Item chosen = FULL_COURSE.get(RNG.nextInt(FULL_COURSE.size()));
        return new ItemStack(chosen);
    }

    // ---------------------------
    // 2) Distance message: "Return home safe!"
    // ---------------------------
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();

        // check once per second
        if (server.getTickCount() % 20 != 0) return;

        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                Villager partner = getRememberedPartnerOrFind(level, player);
                if (partner == null) continue;

                double dist = player.distanceTo(partner);
                var pdata = player.getPersistentData();

                boolean warned = pdata.getBoolean(P_TAG_WARNED);

                if (dist > 16 && !warned) {
                    player.displayClientMessage(
                            net.minecraft.network.chat.Component.literal(partner.getName().getString() + ": Return home safe!"),
                            false
                    );
                    pdata.putBoolean(P_TAG_WARNED, true);
                }

                // reset warning once you come back close enough
                if (dist <= 12 && warned) {
                    pdata.putBoolean(P_TAG_WARNED, false);
                }
            }
        }
    }

    // ---------------------------
    // Partner finding helpers
    // ---------------------------
    private static Villager getRememberedPartnerOrFind(ServerLevel level, ServerPlayer player) {
        var pdata = player.getPersistentData();

        if (pdata.hasUUID(P_TAG_PARTNER)) {
            UUID id = pdata.getUUID(P_TAG_PARTNER);
            if (level.getEntity(id) instanceof Villager v && isPartnerOf(v, player)) {
                return v;
            }
        }

        Villager found = findPartner(level, player, 24);
        if (found != null) {
            pdata.putUUID(P_TAG_PARTNER, found.getUUID());
        }
        return found;
    }

    private static Villager findPartner(ServerLevel level, ServerPlayer player, double radius) {
        AABB box = player.getBoundingBox().inflate(radius);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);

        Villager best = null;
        double bestD = Double.MAX_VALUE;

        for (Villager v : villagers) {
            if (!isPartnerOf(v, player)) continue;
            double d = v.distanceToSqr(player);
            if (d < bestD) {
                bestD = d;
                best = v;
            }
        }
        return best;
    }

    private static boolean isPartnerOf(Villager v, ServerPlayer player) {
        var data = v.getPersistentData();
        if (!"partner".equals(data.getString(TAG_ROLE))) return false;
        if (!data.hasUUID(TAG_GUARDIAN)) return false;
        return data.getUUID(TAG_GUARDIAN).equals(player.getUUID());
    }

    private static void giveToPlayerOrDrop(ServerLevel level, ServerPlayer player, Villager villager, ItemStack stack) {
        boolean added = player.getInventory().add(stack.copy());
        if (!added) {
            ItemEntity drop = new ItemEntity(level, villager.getX(), villager.getY() + 1.0, villager.getZ(), stack.copy());
            level.addFreshEntity(drop);
        }
    }
}

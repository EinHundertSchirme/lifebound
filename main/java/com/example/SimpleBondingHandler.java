package com.example;

import com.example.lifebound.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SimpleBondingHandler {

    @SubscribeEvent
    public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;

        Player player = event.getEntity();
        if (!player.isCrouching()) return;

        // Require bonding_extract in main hand
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(ModItems.bonding_extract.get())) return;

        // =========================
        // VILLAGERS ONLY
        // =========================
        if (!(event.getTarget() instanceof Villager villager)) return;

        // Determine "home" (player bed > current position)
        BlockPos home = player.blockPosition();
        if (player instanceof ServerPlayer sp) {
            BlockPos respawn = sp.getRespawnPosition();
            if (respawn != null) {
                home = respawn;
            }
        }

        // Longer pregnancy: testing at 6000 ticks (~5 min)
        boolean started = VillagerPregnancyHandler.startVillagerPregnancy(
                villager,
                player,
                6000,
                home
        );

        if (!started) {
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("Already pregnant."),
                    true
            );
            event.setCanceled(true);
            return;
        }

        // Partner role — only assigned once
        var data = villager.getPersistentData();
        if (!data.contains("HouseholdRole")) {
            data.putString("HouseholdRole", "partner");

            // Heart particles to indicate bond
            if (villager.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                sl.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.HEART,
                        villager.getX(),
                        villager.getY() + 1.0,
                        villager.getZ(),
                        10,
                        0.4,
                        0.4,
                        0.4,
                        0.02
                );
            }

            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("A bond has formed."),
                    true
            );
        } else {
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("Bond successful."),
                    true
            );
        }

        // Consume 1 bonding_extract
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        event.setCanceled(true);
    }
}

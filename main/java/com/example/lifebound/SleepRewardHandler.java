package com.example.lifebound;

import com.example.lifebound.item.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class SleepRewardHandler {

    private static final float heartthrob_CHANCE = 0.50f; // 68%
//RANDOMISED!
    @SubscribeEvent
    public static void onPlayerSleep(PlayerSleepInBedEvent event) {
        Player player = event.getEntity();

        if (player.level().isClientSide()) return;

        // 68% chance to give Sleep Residue
        if (player.getRandom().nextFloat() < heartthrob_CHANCE) {
            player.getInventory().add(
                    new ItemStack(ModItems.heartthrob.get())
            );
        }
    }
}

package com.example;

import com.example.lifebound.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CareGiftHandler {

    private static final String TAG_LAST_GIFT_DAY = "LastGiftDay";
    private static final String TAG_ROLE = "HouseholdRole";
    private static final String TAG_CARE = "CarePoints";

    @SubscribeEvent
    public static void onRightClickVillager(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;

        if (!(event.getTarget() instanceof Villager villager)) return;

        Player player = event.getEntity();

        // Sneak-to-gift so we don't fight villager trading UI
        if (!player.isCrouching()) return;

        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) return;

        // Don't treat bonding_extract as a gift; let your bonding handler handle it
        if (stack.is(ModItems.bonding_extract.get())) return;

        var data = villager.getPersistentData();

        // Only partner villagers accept gifts
        if (!"partner".equals(data.getString(TAG_ROLE))) return;

        // Gift rules:
        boolean isFood = stack.isEdible(); // includes modded foods too
        boolean isFlower = stack.is(ItemTags.FLOWERS) || stack.is(ItemTags.SMALL_FLOWERS) || stack.is(ItemTags.TALL_FLOWERS);
        boolean isSleepResidue = stack.is(ModItems.heartthrob.get());

        if (!isFood && !isFlower && !isSleepResidue) return;

        // Care gain values (tweak anytime)
        int gain = 1;
        if (isFlower) gain = 2;
        if (isSleepResidue) gain = 3;

        int care = data.getInt(TAG_CARE);
        data.putInt(TAG_CARE, care + gain);
        long day = event.getLevel().getDayTime() / 24000L;
        data.putLong(TAG_LAST_GIFT_DAY, day);


        // Particles
        if (villager.level() instanceof ServerLevel sl) {
            sl.sendParticles(
                    ParticleTypes.HEART,
                    villager.getX(), villager.getY() + 1.0, villager.getZ(),
                    6, 0.35, 0.35, 0.35, 0.02
            );
        }

        // Consume 1 gift item
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        // Prevent trading UI / other interactions
        event.setCanceled(true);

        // Optional: tiny feedback (actionbar)
        player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("Care +" + gain),
                true
        );
    }
}

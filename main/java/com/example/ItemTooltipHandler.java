package com.example;

import com.example.lifebound.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "lifebound", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ItemTooltipHandler {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {

        // Check if the hovered item is Sleep Residue
        if (event.getItemStack().is(ModItems.heartthrob.get())) {

            // Add a gray italic tooltip line
            event.getToolTip().add(
                    Component.literal("Excited?")
                            .withStyle(ChatFormatting.DARK_PURPLE,
                                    net.minecraft.ChatFormatting.ITALIC)
            );
        }if (event.getItemStack().is(ModItems.bonding_extract.get())) {
            event.getToolTip().add(
                    Component.literal("Offer your heart.")
                            .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE,
                                    net.minecraft.ChatFormatting.ITALIC)
            );
        }

    }
}


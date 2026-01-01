package com.example.lifebound.item;

import com.example.lifebound.lifebound;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(
        modid = lifebound.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD
)
public class ModItems {

    // ===== ITEM REGISTRY =====
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, lifebound.MODID);

    // ===== ITEMS =====
    public static final RegistryObject<Item> heartthrob = ITEMS.register(
            "heartthrob",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> bonding_extract = ITEMS.register(
            "bonding_extract",
            () -> new Item(new Item.Properties().stacksTo(16))
    );

    // ===== CREATIVE TAB =====
    @SubscribeEvent
    public static void addItemsToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(heartthrob.get());
            event.accept(bonding_extract.get());
        }
    }
}

package com.gmail.picono435.beyondtheendcompass;

import com.gmail.picono435.beyondtheendcompass.item.StructureCompassItem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;
import org.spongepowered.configurate.serialize.SerializationException;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Mod(BeyondTheEndCompass.MODID)
public class BeyondTheEndCompass {

    public static final String MODID = "beyondtheendcompass";
    public static final Logger LOGGER = LogUtils.getLogger();
    private static List<StructureCompassItem> compasses = new ArrayList<>();
    private static ConfigurationNode config;

    public BeyondTheEndCompass() {
        MinecraftForge.EVENT_BUS.register(this);

        try {
            HoconConfigurationLoader configLoader = HoconConfigurationLoader.builder()
                    .path(Paths.get(BeyondTheEndCompass.class.getClassLoader().getResource("compasses.conf").toURI()))
                    .build();
            config = configLoader.load();
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class CommonModEvents {
        @SubscribeEvent
        public static void onRegisterEvent(RegisterEvent event) {
            event.register(ForgeRegistries.Keys.ITEMS, helper -> {
                try {
                    for(ConfigurationNode node : config.node("compasses").getList(ConfigurationNode.class)) {
                        String structure = node.node("structure").getString();
                        List<String> lore = node.node("lore").getList(String.class);
                        StructureCompassItem item = new StructureCompassItem(ResourceKey.create(Registry.STRUCTURE_REGISTRY, new ResourceLocation(structure)), lore);
                        helper.register(new ResourceLocation(MODID, "compass_" + structure.replace(":", "_")), item);
                        compasses.add(item);
                    }
                } catch (SerializationException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                for(StructureCompassItem compass : compasses) {
                    ItemProperties.register(compass, new ResourceLocation("angle"), new CompassItemPropertyFunction((clientLevel, itemStack, entity) -> {
                        return StructureCompassItem.getTargetPosition(itemStack.getOrCreateTag());
                    }));
                }
            });
        }
    }
}

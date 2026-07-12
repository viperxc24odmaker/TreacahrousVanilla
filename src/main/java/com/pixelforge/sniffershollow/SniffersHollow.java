package com.pixelforge.sniffershollow;

import com.pixelforge.sniffershollow.config.HollowConfig;
import com.pixelforge.sniffershollow.entity.HollowSnifferEntity;
import com.pixelforge.sniffershollow.entity.StalkingAxleEntity;
import com.pixelforge.sniffershollow.item.SniffersCallItem;
import com.pixelforge.sniffershollow.rage.RageState;
import com.pixelforge.sniffershollow.spawn.HollowSpawner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class SniffersHollow implements ModInitializer {
    public static final String MOD_ID = "sniffers_hollow";

    public static final RegistryKey<EntityType<?>> HOLLOW_SNIFFER_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MOD_ID, "hollow_sniffer"));
    public static final EntityType<HollowSnifferEntity> HOLLOW_SNIFFER =
            Registry.register(Registries.ENTITY_TYPE, HOLLOW_SNIFFER_KEY,
                    EntityType.Builder.create(HollowSnifferEntity::new, SpawnGroup.CREATURE)
                            .dimensions(1.9f, 1.75f)
                            .build(HOLLOW_SNIFFER_KEY));

    public static final RegistryKey<EntityType<?>> STALKING_AXLE_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MOD_ID, "stalking_axle"));
    public static final EntityType<StalkingAxleEntity> STALKING_AXLE =
            Registry.register(Registries.ENTITY_TYPE, STALKING_AXLE_KEY,
                    EntityType.Builder.create(StalkingAxleEntity::new, SpawnGroup.MONSTER)
                            .dimensions(0.75f, 0.42f)
                            .build(STALKING_AXLE_KEY));

    public static final Item SNIFFERS_CALL = registerCall();

    private static Item registerCall() {
        Identifier id = Identifier.of(MOD_ID, "sniffers_call");
        return Registry.register(Registries.ITEM, id,
                new SniffersCallItem(new Item.Settings()
                        .maxCount(16)
                        .registryKey(RegistryKey.of(RegistryKeys.ITEM, id))));
    }

    @Override
    public void onInitialize() {
        HollowConfig.load();
        FabricDefaultAttributeRegistry.register(HOLLOW_SNIFFER, HollowSnifferEntity.createHollowAttributes());
        FabricDefaultAttributeRegistry.register(STALKING_AXLE, StalkingAxleEntity.createAxleAttributes());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
                .register(entries -> entries.add(SNIFFERS_CALL));

        ServerTickEvents.END_WORLD_TICK.register(HollowSpawner::tick);

        // While a sniffer is raging, remove any mob that loads/spawns in its zone.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (RageState.blocks(entity)) entity.discard();
        });

        // Hand every player a Sniffer's Call the first time they join.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity pl = handler.player;
            if (!pl.getCommandTags().contains("tv_starter")) {
                pl.addCommandTag("tv_starter");
                pl.giveItemStack(new ItemStack(SNIFFERS_CALL));
            }
        });
    }
}

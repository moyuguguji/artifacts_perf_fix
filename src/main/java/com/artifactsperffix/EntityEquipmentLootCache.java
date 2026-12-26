package com.artifactsperffix;

import artifacts.Artifacts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Caches EntityType -> entity equipment LootTable ResourceKey lookups to avoid per-spawn
 * string manipulation and ResourceLocation/ResourceKey allocation in NaturalSpawnerMixin.
 */
public final class EntityEquipmentLootCache {
    private static final ConcurrentHashMap<EntityType<?>, ResourceKey<LootTable>> KEY_CACHE = new ConcurrentHashMap<>();

    private EntityEquipmentLootCache() {
    }

    public static ResourceKey<LootTable> getLootTableKey(EntityType<?> entityType) {
        if (Artifacts.CONFIG != null && Artifacts.CONFIG.general.entityEquipmentChance.get() <= 0.0) {
            return BuiltInLootTables.EMPTY;
        }
        return KEY_CACHE.computeIfAbsent(entityType, type -> {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String path = id.toShortLanguageKey().replace('.', '/');
            return ResourceKey.create(Registries.LOOT_TABLE, Artifacts.id("entity_equipment/" + path));
        });
    }

    public static void clear() {
        KEY_CACHE.clear();
    }
}

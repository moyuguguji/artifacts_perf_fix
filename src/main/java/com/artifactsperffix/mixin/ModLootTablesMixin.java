package com.artifactsperffix.mixin;

import artifacts.registry.ModLootTables;
import com.artifactsperffix.EntityEquipmentLootCache;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModLootTables.class, remap = false)
public abstract class ModLootTablesMixin {

    @Inject(method = "getEntityEquipmentLootTable", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$cachedLootTableKey(
            EntityType<?> entityType,
            CallbackInfoReturnable<ResourceKey<LootTable>> cir
    ) {
        cir.setReturnValue(EntityEquipmentLootCache.getLootTableKey(entityType));
    }
}

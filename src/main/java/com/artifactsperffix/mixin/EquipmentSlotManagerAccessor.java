package com.artifactsperffix.mixin;

import artifacts.equipment.EquipmentSlotManager;
import artifacts.equipment.EquipmentSlotProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(value = EquipmentSlotManager.class, remap = false)
public interface EquipmentSlotManagerAccessor {
    @Accessor("SLOT_PROVIDERS")
    static Set<EquipmentSlotProvider> artifactsPerfFix$getSlotProviders() {
        throw new AssertionError();
    }
}

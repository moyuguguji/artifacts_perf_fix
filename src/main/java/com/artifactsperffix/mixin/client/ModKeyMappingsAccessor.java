package com.artifactsperffix.mixin.client;

import artifacts.registry.ModKeyMappings;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ModKeyMappings.class, remap = false)
public interface ModKeyMappingsAccessor {
    @Accessor("ACTIVATE_HELIUM_FLAMINGO")
    static KeyMapping artifactsPerfFix$getActivateHeliumFlamingo() {
        throw new AssertionError();
    }
}

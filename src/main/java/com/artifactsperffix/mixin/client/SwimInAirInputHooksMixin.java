package com.artifactsperffix.mixin.client;

import artifacts.component.SwimData;
import artifacts.component.ability.SwimInAir;
import artifacts.event.SwimInAirInputHooks;
import artifacts.platform.PlatformServices;
import artifacts.registry.ModKeyMappings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Supports both isDown() edge detection and single-tick consumeClick() pulses for Helium Flamingo activation,
 * including radial-menu activation of ACTIVATE_HELIUM_FLAMINGO even when it is left unbound in Controls.
 */
@Mixin(value = SwimInAirInputHooks.class, remap = false)
public abstract class SwimInAirInputHooksMixin {
    @Shadow
    private static boolean wasSwimKeyDown;

    @Unique
    private static boolean artifactsPerfFix$wasDedicatedKeyDown;

    @Inject(method = "handleSwimInAirInput", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$handleSwimClickAndEdge(Player player, CallbackInfo ci) {
        SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(player);
        if (swimData != null) {
            KeyMapping activeKey = ModKeyMappings.getHeliumFlamingoKey();
            boolean isSwimKeyDown = activeKey.isDown();
            boolean isSwimKeyPressed = isSwimKeyDown && !wasSwimKeyDown;
            wasSwimKeyDown = isSwimKeyDown;

            KeyMapping dedicatedKey = ModKeyMappingsAccessor.artifactsPerfFix$getActivateHeliumFlamingo();
            if (dedicatedKey != null) {
                boolean dedicatedDown = dedicatedKey.isDown();
                if (dedicatedDown && !artifactsPerfFix$wasDedicatedKeyDown) {
                    isSwimKeyPressed = true;
                }
                artifactsPerfFix$wasDedicatedKeyDown = dedicatedDown;

                if (dedicatedKey != Minecraft.getInstance().options.keySprint) {
                    while (dedicatedKey.consumeClick()) {
                        isSwimKeyPressed = true;
                    }
                }
            }

            if (isSwimKeyPressed && (swimData.isSwimming() ? player.isSwimming() : SwimInAir.canSwim(player))) {
                swimData.toggleSwimming(player);
                swimData.syncSwimming(player);
            }
        }
        ci.cancel();
    }
}

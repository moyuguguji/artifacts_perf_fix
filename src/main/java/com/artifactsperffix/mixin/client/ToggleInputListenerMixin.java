package com.artifactsperffix.mixin.client;

import artifacts.component.ToggleIdentifier;
import artifacts.network.NetworkHandler;
import artifacts.network.ToggleKeyPressedPacket;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Supports both held-edge detection (isDown) and single-tick click pulses (consumeClick)
 * so radial menu / key-injector mods (such as EZActions) reliably toggle Artifacts.
 */
@Mixin(targets = "artifacts.client.ToggleKeyHandlers$ToggleInputListener", remap = false)
public abstract class ToggleInputListenerMixin {
    @Shadow
    @Final
    private KeyMapping key;

    @Shadow
    @Final
    private ToggleIdentifier identifier;

    @Shadow
    private boolean wasToggleKeyDown;

    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$handleClickAndEdge(CallbackInfo ci) {
        boolean isToggleKeyDown = this.key.isDown();
        boolean clicked = false;
        while (this.key.consumeClick()) {
            clicked = true;
        }
        if ((isToggleKeyDown && !this.wasToggleKeyDown) || clicked) {
            NetworkHandler.sendToServer(new ToggleKeyPressedPacket(this.identifier));
        }
        this.wasToggleKeyDown = isToggleKeyDown;
        ci.cancel();
    }
}

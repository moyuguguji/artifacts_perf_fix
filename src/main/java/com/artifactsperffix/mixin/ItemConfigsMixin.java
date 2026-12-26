package com.artifactsperffix.mixin;

import artifacts.Artifacts;
import artifacts.config.ItemConfigs;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemConfigs.class, remap = false)
public abstract class ItemConfigsMixin {
    @Shadow
    private void sendToClients(MinecraftServer server) {
    }

    /**
     * Ensures FileWatcher-triggered config reloads run readValuesFromConfig + sendToClients
     * on the server thread instead of mutating ConfigValues and sending packets off-thread.
     */
    @Inject(method = "onConfigChanged", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$marshalConfigReloadToServerThread(CallbackInfo ci) {
        MinecraftServer server = Artifacts.getCurrentServer();
        if (server != null && !server.isSameThread()) {
            server.execute(() -> {
                MinecraftServer current = Artifacts.getCurrentServer();
                if (current != null) {
                    Artifacts.LOGGER.info("Sending updated item configs to connected clients");
                    ((ItemConfigs) (Object) this).readValuesFromConfig();
                    this.sendToClients(current);
                }
            });
            ci.cancel();
        }
    }
}

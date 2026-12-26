package com.artifactsperffix.mixin.client;

import artifacts.client.CooldownOverlayRenderer;
import com.artifactsperffix.mixin.ItemCooldownsAccessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CooldownOverlayRenderer.class, remap = false)
public abstract class CooldownOverlayRendererMixin {

    /**
     * Skips the every-frame full armor + Curios scan whenever the player has no active item cooldowns.
     */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$skipWhenNoCooldowns(
            GuiGraphics guiGraphics,
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {
        if (Minecraft.getInstance().getCameraEntity() instanceof Player player) {
            if (((ItemCooldownsAccessor) player.getCooldowns()).artifactsPerfFix$getCooldowns().isEmpty()) {
                ci.cancel();
            }
        }
    }
}

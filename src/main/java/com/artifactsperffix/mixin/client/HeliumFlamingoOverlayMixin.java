package com.artifactsperffix.mixin.client;

import artifacts.Artifacts;
import artifacts.client.HeliumFlamingoOverlay;
import artifacts.component.SwimData;
import artifacts.component.ability.SwimInAir;
import artifacts.equipment.EquipmentHelper;
import artifacts.platform.PlatformServices;
import artifacts.registry.ModDataComponents;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HeliumFlamingoOverlay.class, remap = false)
public abstract class HeliumFlamingoOverlayMixin {
    @Shadow
    @Final
    private static ResourceLocation HELIUM_FLAMINGO_ICON;

    /**
     * Fixes two bugs in HeliumFlamingoOverlay#renderOverlay:
     * 1) Checks swimData.getSwimProgress() <= 0.0 BEFORE scanning Curios (eliminates every-frame scan when full/not swimming).
     * 2) Moves RenderSystem.enableBlend() AFTER the progress == 1.0 early return so GL blend state never leaks.
     */
    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private static void artifactsPerfFix$fastLeakFreeRenderOverlay(
            int height,
            GuiGraphics guiGraphics,
            int screenWidth,
            int screenHeight,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!(Minecraft.getInstance().getCameraEntity() instanceof LivingEntity player)) {
            cir.setReturnValue(false);
            return;
        }
        SwimData swimData = PlatformServices.getPlatformHelper().getSwimData(player);
        if (swimData == null) {
            cir.setReturnValue(false);
            return;
        }
        double swimProgress = swimData.getSwimProgress();
        if (swimProgress <= 0.0) {
            cir.setReturnValue(false);
            return;
        }
        if (!EquipmentHelper.hasAbilityActive(ModDataComponents.SWIM_IN_AIR.get(), player, false)) {
            cir.setReturnValue(false);
            return;
        }

        double progress = 1.0 - swimProgress;
        if (progress >= 1.0) {
            cir.setReturnValue(false);
            return;
        }

        int duration = swimData.isSwimming() ? SwimInAir.getFlightDuration(player) : SwimInAir.getRechargeDuration(player);
        if (duration <= 0) {
            cir.setReturnValue(false);
            return;
        }

        height += Artifacts.CONFIG.client.heliumFlamingoOverlayOffset.get();
        int left = screenWidth / 2 + 91;
        int top = screenHeight - height;
        int full = Mth.ceil((progress - 2.0 / duration) * 10.0);
        int partial = Mth.ceil(progress * 10.0) - full;

        RenderSystem.enableBlend();
        for (int i = 0; i < full + partial; i++) {
            guiGraphics.blit(HELIUM_FLAMINGO_ICON, left - i * 8 - 9, top, -90, i < full ? 0 : 9, 0.0F, 9, 9, 32, 16);
        }
        RenderSystem.disableBlend();
        cir.setReturnValue(true);
    }
}

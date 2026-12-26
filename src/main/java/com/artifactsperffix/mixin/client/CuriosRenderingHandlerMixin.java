package com.artifactsperffix.mixin.client;

import artifacts.neoforge.integration.curios.CuriosRenderingHandler;
import com.artifactsperffix.client.ArtifactClientCache;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = CuriosRenderingHandler.class, remap = false)
public abstract class CuriosRenderingHandlerMixin {

    /**
     * Uses per-tick cached first-person glove renderers instead of scanning all Curios slots on every frame.
     */
    @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$cachedRenderArm(
            PoseStack matrixStack,
            MultiBufferSource buffer,
            int light,
            AbstractClientPlayer player,
            HumanoidArm side,
            CallbackInfo ci
    ) {
        InteractionHand hand = side == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        List<ArtifactClientCache.GloveEntry> gloves = ArtifactClientCache.getGloveRenderersForHand(player, hand);
        for (int i = 0; i < gloves.size(); i++) {
            ArtifactClientCache.GloveEntry entry = gloves.get(i);
            entry.renderer().renderFirstPersonArm(matrixStack, buffer, light, player, side, entry.hasFoil());
        }
        ci.cancel();
    }
}

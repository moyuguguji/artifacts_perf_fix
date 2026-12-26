package com.artifactsperffix.mixin;

import artifacts.component.ability.DoubleJump;
import artifacts.equipment.EquipmentHelper;
import artifacts.network.DoubleJumpPacket;
import artifacts.network.NetworkHandler;
import artifacts.registry.ModDataComponents;
import com.artifactsperffix.DoubleJumpStateTracker;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DoubleJumpPacket.class, remap = false)
public abstract class DoubleJumpPacketMixin {

    /**
     * Fixes three issues in DoubleJumpPacket#apply:
     * 1) Moves EquipmentHelper.hasAbilityActive onto the server main thread inside context.queue().
     * 2) Sends 1 batched particle packet (count = 20) instead of 20 separate packets.
     * 3) Enforces single mid-air double jump validation server-side.
     */
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$safeBatchedDoubleJump(NetworkHandler.PayloadContext context, CallbackInfo ci) {
        if (context.player() instanceof ServerPlayer player) {
            context.queue(() -> {
                if (EquipmentHelper.hasAbilityActive(ModDataComponents.DOUBLE_JUMP.get(), player, true)
                        && DoubleJumpStateTracker.tryConsumeAirJump(player)) {
                    DoubleJump.jump(player);
                    ParticleOptions particleType = player.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.POOF;
                    player.serverLevel().sendParticles(
                            particleType,
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            20,
                            0.25,
                            0.1,
                            0.25,
                            0.15
                    );
                }
            });
        }
        ci.cancel();
    }
}

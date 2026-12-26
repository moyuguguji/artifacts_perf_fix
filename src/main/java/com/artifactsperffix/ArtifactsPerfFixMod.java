package com.artifactsperffix;

import com.artifactsperffix.client.ArtifactClientEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

@Mod(ArtifactsPerfFixMod.MOD_ID)
public final class ArtifactsPerfFixMod {
    public static final String MOD_ID = "artifacts_perf_fix";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public ArtifactsPerfFixMod() {
        NeoForge.EVENT_BUS.addListener(this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        NeoForge.EVENT_BUS.addListener(this::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(this::onEntityLeaveLevel);
        NeoForge.EVENT_BUS.addListener(this::onLivingEquipmentChange);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(this::onPlayerChangedDimension);

        if (ModList.get().isLoaded("curios")) {
            CuriosEventBridge.register();
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ArtifactClientEvents.register();
        }

        LOGGER.info("[{}] Loaded Artifacts performance optimizations and state/invalidation fixes.", MOD_ID);
    }

    private void onServerAboutToStart(ServerAboutToStartEvent event) {
        ArtifactTickCache.clearAll();
        EntityEquipmentLootCache.clear();
        DoubleJumpStateTracker.clearAll();
    }

    private void onServerStopped(ServerStoppedEvent event) {
        ArtifactTickCache.clearAll();
        EntityEquipmentLootCache.clear();
        DoubleJumpStateTracker.clearAll();
    }

    private void onDatapackSync(OnDatapackSyncEvent event) {
        EntityEquipmentLootCache.clear();
        if (event.getPlayer() != null) {
            ArtifactTickCache.invalidate(event.getPlayer());
        } else {
            ArtifactTickCache.invalidateAll();
        }
    }

    private void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity living) {
            ArtifactTickCache.remove(living);
            DoubleJumpStateTracker.remove(living.getUUID());
        }
    }

    private void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && event.getSlot().isArmor()) {
            ArtifactTickCache.invalidate(entity);
        }
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArtifactTickCache.invalidate(player);
            ArtifactStateReconciler.reconcilePlayerAttributes(player);
        }
    }

    private void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArtifactTickCache.invalidate(player);
            ArtifactStateReconciler.reconcilePlayerAttributes(player);
        }
    }

    private void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ArtifactTickCache.invalidate(player);
            ArtifactStateReconciler.reconcilePlayerAttributes(player);
        }
    }

    private static final class CuriosEventBridge {
        private static void register() {
            NeoForge.EVENT_BUS.addListener((CurioChangeEvent event) -> {
                LivingEntity entity = event.getEntity();
                if (entity != null && !entity.level().isClientSide()) {
                    ArtifactTickCache.invalidate(entity);
                }
            });
        }
    }
}

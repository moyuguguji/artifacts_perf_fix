package com.artifactsperffix;

import artifacts.config.value.Value;
import artifacts.registry.ModDataComponents;
import net.minecraft.world.entity.LivingEntity;

/**
 * Pure common-class per-tick cache for REDUCED_NIGHT_VISION scale queries on client render frames.
 * Kept separate from client-only classes so EquipmentHelperMixin stays 100% dedicated-server safe.
 */
public final class NightVisionScaleCache {
    private static int cachedEntityId = Integer.MIN_VALUE;
    private static int cachedTick = Integer.MIN_VALUE;
    private static double cachedScale = 0.0;

    private NightVisionScaleCache() {
    }

    public static void clear() {
        cachedEntityId = Integer.MIN_VALUE;
        cachedTick = Integer.MIN_VALUE;
        cachedScale = 0.0;
    }

    public static double getScale(LivingEntity entity) {
        int id = entity.getId();
        int tick = entity.tickCount;
        if (id == cachedEntityId && tick == cachedTick) {
            return cachedScale;
        }
        double[] max = {0.0};
        ArtifactFastEquipment.forEachStack(entity, stack -> {
            Value<Double> component = stack.get(ModDataComponents.REDUCED_NIGHT_VISION.get());
            if (component != null) {
                double val = component.get();
                if (val > max[0]) {
                    max[0] = val;
                }
            }
        });
        cachedEntityId = id;
        cachedTick = tick;
        cachedScale = max[0];
        return max[0];
    }
}

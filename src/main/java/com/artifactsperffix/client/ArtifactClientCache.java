package com.artifactsperffix.client;

import artifacts.client.item.renderer.GloveArtifactRenderer;
import artifacts.config.value.Value;
import artifacts.item.WearableArtifactItem;
import artifacts.registry.ModDataComponents;
import com.artifactsperffix.ArtifactFastEquipment;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-tick client caches that prevent 60~240+ FPS render hooks (night vision scale,
 * cooldown overlay, first-person glove rendering) from rescanning 30+ Curios slots every frame.
 */
public final class ArtifactClientCache {
    private static int cachedNvEntityId = Integer.MIN_VALUE;
    private static int cachedNvTick = Integer.MIN_VALUE;
    private static double cachedNvScale = 0.0;

    private static int cachedArmPlayerId = Integer.MIN_VALUE;
    private static int cachedArmTick = Integer.MIN_VALUE;
    private static List<GloveEntry> cachedMainHandGloves = List.of();
    private static List<GloveEntry> cachedOffHandGloves = List.of();

    private ArtifactClientCache() {
    }

    public static void clear() {
        cachedNvEntityId = Integer.MIN_VALUE;
        cachedNvTick = Integer.MIN_VALUE;
        cachedNvScale = 0.0;
        cachedArmPlayerId = Integer.MIN_VALUE;
        cachedArmTick = Integer.MIN_VALUE;
        cachedMainHandGloves = List.of();
        cachedOffHandGloves = List.of();
    }

    public static double getReducedNightVisionScale(LivingEntity entity) {
        int id = entity.getId();
        int tick = entity.tickCount;
        if (id == cachedNvEntityId && tick == cachedNvTick) {
            return cachedNvScale;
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
        cachedNvEntityId = id;
        cachedNvTick = tick;
        cachedNvScale = max[0];
        return max[0];
    }

    public static List<GloveEntry> getGloveRenderersForHand(AbstractClientPlayer player, InteractionHand hand) {
        int id = player.getId();
        int tick = player.tickCount;
        if (id != cachedArmPlayerId || tick != cachedArmTick) {
            refreshGloveCache(player);
            cachedArmPlayerId = id;
            cachedArmTick = tick;
        }
        return hand == InteractionHand.MAIN_HAND ? cachedMainHandGloves : cachedOffHandGloves;
    }

    private static void refreshGloveCache(AbstractClientPlayer player) {
        List<GloveEntry> main = null;
        List<GloveEntry> off = null;
        var optHandler = CuriosApi.getCuriosInventory(player);
        if (optHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : optHandler.get().getCurios().values()) {
                if (stacksHandler == null) {
                    continue;
                }
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                IDynamicStackHandler cosmeticStacks = stacksHandler.getCosmeticStacks();
                NonNullList<Boolean> renders = stacksHandler.getRenders();
                int slotCount = stacks.getSlots();
                for (int slot = 0; slot < slotCount; slot++) {
                    ItemStack stack = cosmeticStacks.getStackInSlot(slot);
                    if (stack.isEmpty() && renders.size() > slot && Boolean.TRUE.equals(renders.get(slot))) {
                        stack = stacks.getStackInSlot(slot);
                    }
                    if (!stack.isEmpty() && stack.getItem() instanceof WearableArtifactItem) {
                        GloveArtifactRenderer renderer = GloveArtifactRenderer.getGloveRenderer(stack);
                        if (renderer != null) {
                            GloveEntry entry = new GloveEntry(renderer, stack.hasFoil());
                            if ((slot & 1) == 0) {
                                if (main == null) {
                                    main = new ArrayList<>(2);
                                }
                                main.add(entry);
                            } else {
                                if (off == null) {
                                    off = new ArrayList<>(2);
                                }
                                off.add(entry);
                            }
                        }
                    }
                }
            }
        }
        cachedMainHandGloves = main == null ? List.of() : main;
        cachedOffHandGloves = off == null ? List.of() : off;
    }

    public record GloveEntry(GloveArtifactRenderer renderer, boolean hasFoil) {
    }
}

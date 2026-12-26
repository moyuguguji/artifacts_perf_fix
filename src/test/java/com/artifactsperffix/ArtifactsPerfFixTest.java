package com.artifactsperffix;

import artifacts.attribute.DynamicAttributeModifier;
import artifacts.component.SwimData;
import artifacts.component.ability.AttributeModifiers;
import artifacts.component.ability.CureEffects;
import artifacts.component.ability.FluidCollision;
import artifacts.component.ability.SwimInAir;
import artifacts.component.ability.mobeffect.EquipmentMobEffects;
import artifacts.component.ability.mobeffect.PostDamageEffects;
import artifacts.config.ItemConfigs;
import artifacts.effect.MagnetismMobEffect;
import artifacts.equipment.EquipmentHelper;
import artifacts.equipment.EquipmentSlotManager;
import artifacts.event.ArtifactHooks;
import artifacts.item.UmbrellaItem;
import artifacts.neoforge.event.ArtifactHooksNeoForge;
import artifacts.neoforge.integration.curios.CuriosSlotProvider;
import artifacts.neoforge.integration.curios.WearableArtifactCurio;
import artifacts.network.DoubleJumpPacket;
import artifacts.registry.ModLootTables;
import artifacts.world.placement.CeilingHeightFilter;
import artifacts.world.placement.SurfaceFlatnessFilter;
import com.artifactsperffix.mixin.EquipmentSlotManagerAccessor;
import com.artifactsperffix.mixin.ItemCooldownsAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ArtifactsPerfFixTest {
    @Test
    void allCommonMixinTargetsLoadAndTransformCleanly() {
        List<Class<?>> targets = List.of(
                ArtifactHooks.class,
                ArtifactHooksNeoForge.class,
                AttributeModifiers.Entry.class,
                CeilingHeightFilter.class,
                CureEffects.class,
                CuriosSlotProvider.class,
                DoubleJumpPacket.class,
                DynamicAttributeModifier.class,
                EquipmentHelper.class,
                EquipmentMobEffects.Entry.class,
                EquipmentSlotManager.class,
                FluidCollision.class,
                ItemConfigs.class,
                ItemCooldowns.class,
                MagnetismMobEffect.class,
                ModLootTables.class,
                PostDamageEffects.class,
                SurfaceFlatnessFilter.class,
                SwimData.class,
                SwimInAir.class,
                UmbrellaItem.class,
                WearableArtifactCurio.class
        );
        for (Class<?> cls : targets) {
            assertNotNull(cls.getName());
        }
        assertNotNull(EquipmentSlotManagerAccessor.artifactsPerfFix$getSlotProviders());
        ItemCooldowns cooldowns = new ItemCooldowns();
        assertTrue(((ItemCooldownsAccessor) cooldowns).artifactsPerfFix$getCooldowns().isEmpty());
    }

    @Test
    void entityEquipmentLootCacheReturnsSameKeyInstance() {
        var first = ModLootTables.getEntityEquipmentLootTable(EntityType.ZOMBIE);
        var second = ModLootTables.getEntityEquipmentLootTable(EntityType.ZOMBIE);
        assertSame(first, second);
    }

    @Test
    void fastGuardsHandleVanillaItemAndNullEntitySafely() {
        assertFalse(ArtifactFastEquipment.hasAnyArtifactTooltipComponent(new ItemStack(Items.STONE)));
        assertFalse(ArtifactFastEquipment.anyMatchStack(null, stack -> true));
        UUID id = UUID.randomUUID();
        assertDoesNotThrow(() -> {
            DoubleJumpStateTracker.remove(id);
            DoubleJumpStateTracker.clearAll();
            ArtifactTickCache.clearAll();
            EntityEquipmentLootCache.clear();
            NightVisionScaleCache.clear();
        });
    }
}

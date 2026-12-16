package dev.lightoftheworld.item;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** Status effects of the mod. */
public final class ModEffects {

    /** "Walk on Water": still water carries you (sneak to sink). See LivingEntityMixin. */
    public static RegistryEntry<StatusEffect> WATER_WALKING;
    /** "Blessed": a gentle golden glow after an answered prayer; unholy mobs hesitate to come close. */
    public static RegistryEntry<StatusEffect> BLESSED;

    private ModEffects() {
    }

    public static final class Simple extends StatusEffect {
        public Simple(StatusEffectCategory category, int color) {
            super(category, color);
        }
    }

    public static void init() {
        WATER_WALKING = Registry.registerReference(Registries.STATUS_EFFECT, LightOfTheWorld.id("water_walking"),
                new Simple(StatusEffectCategory.BENEFICIAL, 0x7FD8FF));
        BLESSED = Registry.registerReference(Registries.STATUS_EFFECT, LightOfTheWorld.id("blessed"),
                new Simple(StatusEffectCategory.BENEFICIAL, 0xFFD966));
    }
}

package dev.lightoftheworld.cross;

import net.minecraft.util.Rarity;

/**
 * The six crosses. A stronger cross has more powers, works on more kinds of mobs,
 * hits harder and recharges faster.
 */
public enum CrossTier {
    //        name               color     accent    powers power  cooldown  reach  rarity
    WOODEN("Wooden Cross", 0xE7C08A, 0xFFF1C9, 1, 1.00f, 1.00f, 6.0, Rarity.COMMON),
    IRON("Iron Cross", 0xE9EEF5, 0xFFFFFF, 2, 1.25f, 0.92f, 7.0, Rarity.COMMON),
    GOLDEN("Golden Cross", 0xFFD34D, 0xFFF4B0, 3, 1.55f, 0.84f, 8.0, Rarity.UNCOMMON),
    DIAMOND("Diamond Cross", 0x5CF2E6, 0xD8FFFB, 3, 1.95f, 0.76f, 9.0, Rarity.RARE),
    NETHERITE("Netherite Cross", 0xC9A0FF, 0xFFE3A8, 4, 2.45f, 0.68f, 10.5, Rarity.EPIC),
    HOLY("Holy Cross", 0xFFE89A, 0xFFFFFF, 4, 3.30f, 0.55f, 13.0, Rarity.EPIC);

    public final String label;
    /** Color of this cross's light. */
    public final int color;
    /** Second color (cores, sparks). */
    public final int accent;
    /** How many of the four powers it has: Ward, Smite, Sanctuary, Judgment. */
    public final int powers;
    /** Damage multiplier. */
    public final float power;
    /** Cooldown multiplier. */
    public final float cooldownFactor;
    /** Radius of Ward / Sanctuary etc. */
    public final double reach;
    public final Rarity rarity;

    CrossTier(String label, int color, int accent, int powers, float power, float cooldownFactor, double reach, Rarity rarity) {
        this.label = label;
        this.color = color;
        this.accent = accent;
        this.powers = powers;
        this.power = power;
        this.cooldownFactor = cooldownFactor;
        this.reach = reach;
        this.rarity = rarity;
    }

    public boolean has(int slot) {
        return slot < powers;
    }

    /** The weakest cross that has this power. */
    public static CrossTier firstWith(int slot) {
        for (CrossTier t : values()) if (t.has(slot)) return t;
        return HOLY;
    }

    /** Diamond and up: a holy aura that burns unholy mobs that come close. */
    public boolean hasAura() {
        return ordinal() >= DIAMOND.ordinal();
    }

    public boolean atLeast(CrossTier other) {
        return ordinal() >= other.ordinal();
    }
}

package dev.lightoftheworld.cross;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Which mobs a cross works on. Every cross works on the mobs of its own tier and all weaker tiers:
 * <ul>
 *   <li>Wooden: zombies of every kind</li>
 *   <li>Iron: + skeletons, phantoms</li>
 *   <li>Golden: + spiders, creepers, witches, slimes, silverfish, endermites</li>
 *   <li>Diamond: + endermen, blazes, ghasts, magma cubes, piglins, hoglins, zoglins, illagers, vexes, ravagers, wither skeletons</li>
 *   <li>Netherite: + guardians, elder guardians, shulkers, breezes, the creaking, piglin brutes</li>
 *   <li>Holy: every hostile mob, including the Warden, the Wither and the Ender Dragon</li>
 * </ul>
 */
public final class Unholy {

    private static final Map<String, CrossTier> TIER = new HashMap<>();

    private static final Set<String> UNDEAD = Set.of(
            "zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "zombie_horse", "zoglin",
            "skeleton", "stray", "bogged", "parched", "wither_skeleton", "skeleton_horse", "phantom", "wither",
            "zombie_nautilus", "camel_husk");

    private static void put(CrossTier tier, String... ids) {
        for (String id : ids) TIER.put(id, tier);
    }

    static {
        put(CrossTier.WOODEN, "zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "zombie_horse",
                "zombie_nautilus", "camel_husk");
        put(CrossTier.IRON, "skeleton", "stray", "bogged", "parched", "skeleton_horse", "phantom");
        put(CrossTier.GOLDEN, "spider", "cave_spider", "creeper", "witch", "slime", "silverfish", "endermite");
        put(CrossTier.DIAMOND, "enderman", "blaze", "ghast", "magma_cube", "piglin", "hoglin", "zoglin", "pillager",
                "vindicator", "evoker", "vex", "ravager", "illusioner", "wither_skeleton");
        put(CrossTier.NETHERITE, "guardian", "elder_guardian", "shulker", "breeze", "creaking", "piglin_brute");
        put(CrossTier.HOLY, "warden", "wither", "ender_dragon");
    }

    private Unholy() {
    }

    private static String id(Entity e) {
        var key = Registries.ENTITY_TYPE.getId(e.getType());
        return key.getNamespace().equals("minecraft") ? key.getPath() : key.toString();
    }

    /** The weakest cross that works on this mob, or null if crosses never affect it (animals, villagers, players...). */
    public static CrossTier needs(Entity e) {
        CrossTier t = TIER.get(id(e));
        if (t != null) return t;
        // hostile mobs from other mods: only the Holy Cross
        return e instanceof Monster ? CrossTier.HOLY : null;
    }

    public static boolean affects(CrossTier cross, Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive()) return false;
        CrossTier need = needs(e);
        return need != null && cross.atLeast(need);
    }

    /** Is it hostile at all (something some cross could work on)? */
    public static boolean isUnholy(Entity e) {
        return needs(e) != null;
    }

    /** Undead burn in holy light and take extra damage. */
    public static boolean isUndead(Entity e) {
        return UNDEAD.contains(id(e));
    }

    public static Text name(Entity e) {
        return e.getType().getName();
    }
}

package dev.lightoftheworld.item;

import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.cross.CrossItem;
import dev.lightoftheworld.cross.CrossTier;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {

    public static final List<Item> ALL = new ArrayList<>();
    public static final Map<CrossTier, CrossItem> CROSSES = new EnumMap<>(CrossTier.class);

    public static BibleItem HOLY_BIBLE;
    public static CrossItem WOODEN_CROSS, IRON_CROSS, GOLDEN_CROSS, DIAMOND_CROSS, NETHERITE_CROSS, HOLY_CROSS;

    private ModItems() {
    }

    static Text gray(String s) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(Formatting.GRAY));
    }

    static Text colored(String s, int rgb) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(rgb));
    }

    public static <T extends Item> T register(String name, Function<Item.Settings, T> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, LightOfTheWorld.id(name));
        T item = factory.apply(settings.registryKey(key));
        Registry.register(Registries.ITEM, key, item);
        ALL.add(item);
        return item;
    }

    private static final String[] POWER_NAMES = {"Ward", "Smite", "Sanctuary", "Judgment"};
    private static final String[] POWER_KEYS = {"Right click", "R", "G", "H"};
    private static final String[] POWER_INFO = {
            "Raise the cross: unholy mobs are thrown back and flee",
            "A pillar of light strikes the mob you look at",
            "A circle of light no unholy mob can enter; heals you",
            "Rise up: light strikes every unholy mob around you"};
    private static final String[] WORKS_ON = {
            "Zombies, husks, drowned, zombie villagers, zombified piglins",
            "+ skeletons, strays, bogged, phantoms",
            "+ spiders, creepers, witches, slimes, silverfish",
            "+ endermen, blazes, ghasts, piglins, hoglins, illagers, wither skeletons",
            "+ guardians, shulkers, breezes, the creaking, piglin brutes",
            "Every hostile mob, even the Warden, the Wither and the Ender Dragon"};

    private static CrossItem cross(String id, CrossTier tier, ToolMaterial material, float damage, int durability) {
        List<Text> lore = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (tier.has(i)) {
                lore.add(colored("[" + POWER_KEYS[i] + "] " + POWER_NAMES[i], 0xFFFFFF));
                lore.add(gray("    " + POWER_INFO[i]));
            } else {
                lore.add(colored("[" + POWER_KEYS[i] + "] " + POWER_NAMES[i] + " - needs a " + CrossTier.firstWith(i).label, 0x666666));
            }
        }
        lore.add(colored("Works on: ", tier.color));
        lore.add(gray("    " + WORKS_ON[tier.ordinal()]));
        if (tier.hasAura()) lore.add(colored("Holy aura: unholy mobs that come close burn", tier.accent));
        if (tier == CrossTier.HOLY) lore.add(colored("Resurrection: saves you from death (once every 10 min)", 0xFFFFFF));
        lore.add(gray("Undead take extra damage and burn in its light"));
        Item.Settings settings = new Item.Settings().sword(material, damage, -2.4f).rarity(tier.rarity).maxDamage(durability)
                .component(DataComponentTypes.LORE, new LoreComponent(lore));
        if (tier.atLeast(CrossTier.NETHERITE)) settings = settings.fireproof();
        if (tier == CrossTier.HOLY) settings = settings.component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        CrossItem item = register(id, s -> new CrossItem(s, tier), settings);
        CROSSES.put(tier, item);
        return item;
    }

    public static void init() {
        HOLY_BIBLE = register("holy_bible", BibleItem::new, new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        colored("Right click to read", 0xFFE7A0),
                        colored("Sneak + right click (or V) to pray", 0xFFE7A0),
                        gray("To learn to pray: read it inside a church,"),
                        gray("then pray before you sleep.")))));

        WOODEN_CROSS = cross("wooden_cross", CrossTier.WOODEN, ToolMaterial.WOOD, 2.0f, 180);
        IRON_CROSS = cross("iron_cross", CrossTier.IRON, ToolMaterial.IRON, 2.5f, 420);
        GOLDEN_CROSS = cross("golden_cross", CrossTier.GOLDEN, ToolMaterial.GOLD, 3.5f, 520);
        DIAMOND_CROSS = cross("diamond_cross", CrossTier.DIAMOND, ToolMaterial.DIAMOND, 3.0f, 1800);
        NETHERITE_CROSS = cross("netherite_cross", CrossTier.NETHERITE, ToolMaterial.NETHERITE, 3.5f, 2600);
        HOLY_CROSS = cross("holy_cross", CrossTier.HOLY, ToolMaterial.NETHERITE, 6.0f, 6000);

        Registry.register(Registries.ITEM_GROUP, LightOfTheWorld.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(HOLY_CROSS))
                .displayName(Text.literal("Light of the World"))
                .entries((context, entries) -> {
                    for (Item item : ALL) entries.add(item);
                })
                .build());
    }
}

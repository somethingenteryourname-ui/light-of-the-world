package dev.lightoftheworld.block;

import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.item.ModItems;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;

import java.util.List;

public final class ModBlocks {

    public static Block CHURCH_ALTAR;
    public static Item CHURCH_ALTAR_ITEM;

    private ModBlocks() {
    }

    private static Text line(String s, Formatting f) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(f));
    }

    public static void init() {
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, LightOfTheWorld.id("church_altar"));
        CHURCH_ALTAR = Registry.register(Registries.BLOCK, key, new AltarBlock(AbstractBlock.Settings.create()
                .registryKey(key).mapColor(MapColor.WHITE).strength(3.5f, 1200f).requiresTool().nonOpaque()
                .luminance(s -> 10).sounds(BlockSoundGroup.STONE)));
        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, LightOfTheWorld.id("church_altar"));
        CHURCH_ALTAR_ITEM = Registry.register(Registries.ITEM, itemKey, new BlockItem(CHURCH_ALTAR,
                new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey().rarity(Rarity.UNCOMMON)
                        .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                                line("Every church has one. The area around it", Formatting.GRAY),
                                line("counts as a church (build your own!).", Formatting.GRAY),
                                line("Right click to kneel and pray here.", Formatting.YELLOW))))));
        ModItems.ALL.add(CHURCH_ALTAR_ITEM);
    }
}

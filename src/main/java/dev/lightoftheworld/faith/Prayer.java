package dev.lightoftheworld.faith;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

/**
 * The prayers you can pray once your prayers are heard. Each needs a faith level and has a cooldown (seconds).
 * The verse is shown in the prayer menu (King James Version).
 */
public enum Prayer {
    EVENING("evening", "Evening Prayer", 1, 0, 0xFFE7A0,
            "Pray before you sleep: you wake up rested and blessed.",
            "I will both lay me down in peace, and sleep: for thou, LORD, only makest me dwell in safety.", "Psalm 4:8"),
    HEALING("healing", "Prayer for Healing", 1, 240, 0xFF7A8A,
            "Heals you completely and cures poison, wither and other harm.",
            "Heal me, O LORD, and I shall be healed; save me, and I shall be saved: for thou art my praise.", "Jeremiah 17:14"),
    BREAD("bread", "Daily Bread", 1, 420, 0xF2C46B,
            "Bread falls from heaven like manna.",
            "Give us this day our daily bread.", "Matthew 6:11"),
    GUIDANCE("guidance", "Prayer for Guidance", 1, 90, 0xBFE6FF,
            "A guiding star leads you to the nearest church.",
            "Thy word is a lamp unto my feet, and a light unto my path.", "Psalm 119:105"),
    PROTECTION("protection", "Prayer for Protection", 2, 420, 0xE8E8FF,
            "The armor of God: Resistance and Absorption for 3 minutes.",
            "He shall cover thee with his feathers, and under his wings shalt thou trust: his truth shall be thy shield and buckler.", "Psalm 91:4"),
    HARVEST("harvest", "Blessing of the Harvest", 2, 540, 0x9CE36B,
            "Crops around you ripen, saplings grow and animals are blessed to have young.",
            "While the earth remaineth, seedtime and harvest, and cold and heat, and summer and winter, and day and night shall not cease.", "Genesis 8:22"),
    STORM("storm", "Peace, Be Still", 3, 720, 0x9FC9FF,
            "Calms the rain and the thunderstorm for a whole day.",
            "And he arose, and rebuked the wind, and said unto the sea, Peace, be still. And the wind ceased, and there was a great calm.", "Mark 4:39"),
    DELIVERANCE("deliverance", "Prayer for Deliverance", 3, 300, 0xFFF2B0,
            "Holy light bursts out of you: every hostile mob around is thrown back, burned and flees.",
            "The righteous cry, and the LORD heareth, and delivereth them out of all their troubles.", "Psalm 34:17"),
    WATER("water", "Walk on Water", 4, 480, 0x6FD3FF,
            "For 90 seconds you can walk on still water. Sneak to sink.",
            "And when Peter was come down out of the ship, he walked on the water, to go to Jesus.", "Matthew 14:29"),
    LIGHT("light", "Let There Be Light", 5, 1200, 0xFFF6D0,
            "Ends the night: the sun rises over the world.",
            "And God said, Let there be light: and there was light.", "Genesis 1:3");

    public final String id;
    public final String title;
    /** Faith level needed (1..5). */
    public final int level;
    /** Cooldown in seconds. */
    public final int cooldown;
    public final int color;
    public final String description;
    public final String verse;
    public final String reference;

    Prayer(String id, String title, int level, int cooldown, int color, String description, String verse, String reference) {
        this.id = id;
        this.title = title;
        this.level = level;
        this.cooldown = cooldown;
        this.color = color;
        this.description = description;
        this.verse = verse;
        this.reference = reference;
    }

    /** The picture shown next to it in the prayer menu. */
    public Item icon() {
        return switch (this) {
            case EVENING -> Items.CANDLE;
            case HEALING -> Items.GLISTERING_MELON_SLICE;
            case BREAD -> Items.BREAD;
            case GUIDANCE -> Items.COMPASS;
            case PROTECTION -> Items.SHIELD;
            case HARVEST -> Items.WHEAT;
            case STORM -> Items.LIGHTNING_ROD;
            case DELIVERANCE -> Items.BELL;
            case WATER -> Items.HEART_OF_THE_SEA;
            case LIGHT -> Items.SUNFLOWER;
        };
    }

    public static Prayer byIndex(int i) {
        Prayer[] all = values();
        return i >= 0 && i < all.length ? all[i] : null;
    }
}

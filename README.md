# Light of the World

A **Minecraft 1.21.11 (Fabric)** mod about Jesus. Real **churches** stand in the world, you can craft a **Holy Bible** and read it, you **learn to pray** by going to church and praying before you sleep, and after that your **prayers are really answered**. You can also craft **crosses**: the stronger the cross, the more powers it has and the more kinds of mobs it works on. Everything comes with dramatic light from heaven, kneeling and cross animations (first and third person).

## Install

1. Install **Fabric Loader** for 1.21.11 and put **Fabric API** (for 1.21.11) in your `mods` folder.
2. Put `light-of-the-world-1.0.0.jar` in your `mods` folder.
3. Churches only appear in **new chunks**, so explore new land (or start a new world). Everything is also in the **Light of the World** creative tab.

## Churches

Four kinds of real churches generate in the world, each with a bell tower and bell, a golden cross on top, stained glass windows, pews, a red carpet aisle, chandeliers, a raised chancel, a big golden cross behind the **Church Altar**, candles, a lectern and a chest (with a Holy Bible, bread, candles, gold and sometimes a cross):

| Church | Where |
|---|---|
| Stone Church | plains, meadows, forests, flower forests, cherry groves |
| Timber Church (spruce and dark oak) | taiga, snowy plains and taiga, groves, dark forests, swamps |
| Desert Church (sandstone, red roof) | deserts, savannas, badlands |
| **Cathedral** (rare): two towers, side aisles, rose window, huge golden cross | plains, sunflower plains, meadows |

Anywhere within 16 blocks of a **Church Altar** counts as inside a church, so you can also build your own church around a crafted altar. `/faith church` tells you if you are in a church and where the nearest one is.

## The Holy Bible and learning to pray

**Right click** the Bible to open it: two parchment pages with well known passages (King James Version), turned with the arrows.

**To learn to pray** (a panel next to your hotbar shows your progress while you hold the Bible):

1. **Read the Bible inside a church** (turn at least one page).
2. **Pray before you go to sleep**: press **V** (or sneak + right click the Bible). You kneel, fold your hands and bow your head. You can also right click a Church Altar to kneel and pray at it.
3. **Sleep through the night** (lie down within 5 minutes of praying).

When you wake up, your prayers are heard: you are held still while golden light gathers around you, a pillar of light comes down from the sky onto you, you rise with your arms open, god rays turn behind you and a cross of light shines over your head.

## Prayers (press V with a Bible in your inventory)

Every answered prayer: you kneel, light gathers, then a pillar of light comes down onto you and the prayer happens. Prayers need a faith level and have a cooldown.

| Prayer | Faith | What happens |
|---|---|---|
| Evening Prayer | 1 | Pray before sleeping: wake up rested and blessed (Regeneration, Luck, +faith) |
| Prayer for Healing | 1 | Full health, cures poison, wither and other harm |
| Daily Bread | 1 | Bread falls from heaven like manna |
| Prayer for Guidance | 1 | A guiding star floats ahead of you to the nearest church |
| Prayer for Protection | 2 | Resistance and Absorption for 3 minutes |
| Blessing of the Harvest | 2 | Crops around you ripen, saplings grow, animals are blessed to have young |
| Peace, Be Still | 3 | Calms rain and thunderstorms for a whole day |
| Prayer for Deliverance | 3 | Holy light bursts out: hostile mobs are thrown back, burned and flee |
| Walk on Water | 4 | Walk on still water for 90 seconds (sneak to sink) |
| Let There Be Light | 5 | At night: the sun rises over the world |

**Faith** grows by reading the Bible each day (more in a church), praying at an altar, praying before sleep, answered prayers and defeating unholy mobs with a cross. Levels: 1 Seeker, 2 Believer, 3 Disciple, 4 Devoted, 5 Shepherd. Higher faith also makes your crosses stronger (+8% per level). After an answered prayer you are **Blessed** for a while: undead lose interest in you.

## Crosses

| Key | Power |
|---|---|
| **Right click** | **Ward**: thrust the cross up, a cross of light flares and unholy mobs in front of you are burned, thrown back and flee |
| **R** | **Smite**: point the cross, a pillar of light strikes the mob you look at |
| **G** | **Sanctuary**: plant the cross, a circle of light opens that unholy mobs can't enter and that heals you |
| **H** | **Judgment**: rise up with both arms raised, a giant cross of light opens in the sky and light strikes every unholy mob around |

| Cross | Powers | Works on |
|---|---|---|
| Wooden Cross | Ward | zombies, husks, drowned, zombie villagers, zombified piglins |
| Iron Cross | + Smite | + skeletons, strays, bogged, phantoms |
| Golden Cross | + Sanctuary | + spiders, creepers, witches, slimes, silverfish, endermites |
| Diamond Cross | + holy aura (nearby unholy mobs burn) | + endermen, blazes, ghasts, magma cubes, piglins, hoglins, illagers, vexes, ravagers, wither skeletons |
| Netherite Cross | + Judgment | + guardians, shulkers, breezes, the creaking, piglin brutes |
| **Holy Cross** | all, strongest, + **Resurrection** (saves you from death every 10 minutes) | every hostile mob, even the Warden, the Wither and the Ender Dragon |

Undead take extra damage and catch fire in holy light. Melee hits with a cross also burn the mobs it works on. If a cross is too weak for a mob, the mob just shrugs it off (it tells you which cross you need).

## Recipes

* **Holy Bible** (shapeless): book + gold ingot + leather + red dye
* **Church Altar**: `white carpet, candle, white carpet / quartz block, gold block, quartz block / 3 quartz blocks`
* **Wooden Cross**: `_ stick _ / stick planks stick / _ stick _`
* **Iron Cross**: 4 iron ingots around a Wooden Cross (top, left, right, bottom)
* **Golden Cross**: 4 gold ingots around an Iron Cross
* **Diamond Cross**: 4 diamonds around a Golden Cross
* **Netherite Cross**: smithing table: netherite upgrade + Diamond Cross + netherite ingot
* **Holy Cross**: `gold block, nether star, gold block / totem of undying, Netherite Cross, totem of undying / gold block, Holy Bible, gold block`

## Commands and settings

* `/faith` your faith level and your path to prayer, `/faith church` church finder
* Cheats: `/faith add <points>`, `/faith unlock` (plays the revelation), `/faith reset`, `/faith nocooldown`
* Keys can be changed in Options > Controls > Light of the World. If you also have Great Blades or Power Ascension, they use R / G / H too: the cross keys only do something while you hold a cross.
* `config/lightoftheworld.json`: damage and cooldown multipliers, church radius, how long before sleep a prayer counts, particles, camera shake, animations.

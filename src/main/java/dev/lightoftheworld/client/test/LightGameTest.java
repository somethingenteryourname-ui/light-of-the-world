package dev.lightoftheworld.client.test;

import dev.lightoftheworld.client.BibleScreen;
import dev.lightoftheworld.client.PrayerScreen;
import dev.lightoftheworld.cross.CrossPowers;
import dev.lightoftheworld.cross.CrossTier;
import dev.lightoftheworld.faith.Church;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayer;
import dev.lightoftheworld.faith.Prayers;
import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.item.ModEffects;
import dev.lightoftheworld.item.ModItems;
import dev.lightoftheworld.util.Scheduler;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.Set;

/**
 * Automated visual check, only run by the GitHub "visual test" job (never in normal play).
 * Builds the churches, reads the Bible, prays, plays the revelation, answers prayers and uses every cross power
 * in a real game, taking screenshots (published to the fx-test branch).
 */
public class LightGameTest implements FabricClientGameTest {

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private static void view(ClientGameTestContext ctx, Perspective perspective) {
        ctx.runOnClient(mc -> mc.options.setPerspective(perspective));
    }

    private static int groundY(ServerWorld w, int x, int z) {
        w.getChunk(x >> 4, z >> 4);
        return w.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
    }

    private static void place(TestSingleplayerContext sp, double x, double z, float yaw, float pitch) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            int y = groundY(w, (int) Math.floor(x), (int) Math.floor(z));
            p.teleport(w, x, y, z, Set.of(), yaw, pitch, false);
        });
    }

    private static void tp(TestSingleplayerContext sp, double x, double y, double z, float yaw, float pitch) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.teleport((ServerWorld) p.getEntityWorld(), x, y, z, Set.of(), yaw, pitch, false);
        });
    }

    private static void give(TestSingleplayerContext sp, Item item) {
        sp.getServer().runOnServer(server -> player(server).setStackInHand(Hand.MAIN_HAND, new ItemStack(item)));
    }

    private static void mobs(TestSingleplayerContext sp, String type, int count, double dist) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            for (int i = 0; i < count; i++) {
                double a = (i - (count - 1) / 2.0) * 0.32;
                server.getCommandManager().parseAndExecute(server.getCommandSource(),
                        String.format("summon %s %.1f %.1f %.1f {PersistenceRequired:1b,NoAI:1b}", type,
                                p.getX() + Math.sin(a) * dist, p.getY(), p.getZ() + Math.cos(a) * dist));
            }
        });
    }

    private static void clean(TestSingleplayerContext sp) {
        sp.getServer().runOnServer(server -> {
            Scheduler.clear();
            Vfx.clearAll();
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) Prayers.forget(p);
        });
        sp.getServer().runCommand("kill @e[type=!player]");
    }

    /** Shots at the given ticks. */
    private static void shots(ClientGameTestContext ctx, String name, int... at) {
        int waited = 0;
        for (int t : at) {
            ctx.waitTicks(Math.max(1, t - waited));
            waited = t;
            ctx.takeScreenshot(name + "_" + t);
        }
    }

    private static void stage(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, Item item) {
        clean(sp);
        place(sp, x + 0.5, 0.5, 0, 8);
        sp.getClientWorld().waitForChunksRender();
        give(sp, item);
        ctx.waitTicks(5);
    }

    private static void cross(TestSingleplayerContext sp, int slot) {
        sp.getServer().runOnServer(server -> CrossPowers.use(player(server), slot));
    }

    private static void pray(TestSingleplayerContext sp, Prayer prayer) {
        sp.getServer().runOnServer(server -> Prayers.request(player(server), prayer == null ? -1 : prayer.ordinal()));
    }

    /** Builds a church with the game's own /place command and photographs it outside and inside. */
    private static void church(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, String id, String name) {
        clean(sp);
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            int y = groundY(w, x, 0);
            p.teleport(w, x + 0.5, y + 26, -34.5, Set.of(), 0, 28, false);
            p.getAbilities().flying = true;
            p.sendAbilitiesUpdate();
        });
        ctx.waitTicks(40);
        sp.getClientWorld().waitForChunksRender();
        sp.getServer().runOnServer(server -> {
            ServerWorld w = (ServerWorld) player(server).getEntityWorld();
            int y = groundY(w, x, 0);
            server.getCommandManager().parseAndExecute(server.getCommandSource(),
                    "place structure lightoftheworld:" + id + " " + x + " " + y + " 0");
        });
        ctx.waitTicks(30);
        sp.getClientWorld().waitForChunksRender();
        ctx.waitTicks(10);
        ctx.takeScreenshot("c_" + name + "_air");
        // fly around to the front and inside, near the altar
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            BlockPos altar = null;
            for (int dx = -32; dx <= 32 && altar == null; dx += 16) {
                for (int dz = -32; dz <= 48 && altar == null; dz += 16) {
                    altar = Church.findAltar(w, new BlockPos(x + dx, groundY(w, x + dx, dz), dz));
                }
            }
            System.out.println("CHURCH_TEST " + id + " altar=" + altar);
            if (altar != null) {
                p.teleport(w, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5, Set.of(), 0, 0, false);
                // look back down the nave, away from the altar
                var facing = w.getBlockState(altar).get(dev.lightoftheworld.block.AltarBlock.FACING);
                double fx = facing.getOffsetX(), fz = facing.getOffsetZ();
                p.teleport(w, altar.getX() + 0.5 + fx * 1.5, altar.getY() + 0.6, altar.getZ() + 0.5 + fz * 1.5, Set.of(),
                        (float) (Math.toDegrees(Math.atan2(-fx, fz))), 5, false);
            }
        });
        ctx.waitTicks(10);
        sp.getClientWorld().waitForChunksRender();
        ctx.takeScreenshot("c_" + name + "_inside_nave");
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ(), Set.of(), p.getYaw() + 180f, 10, false);
        });
        ctx.waitTicks(5);
        ctx.takeScreenshot("c_" + name + "_inside_altar");
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.getAbilities().flying = false;
            p.sendAbilitiesUpdate();
        });
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(6);
            mc.options.getSimulationDistance().setValue(6);
        });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("gamerule doDaylightCycle false");
            sp.getServer().runCommand("gamemode creative @a");
            ctx.setScreen(() -> null);

            // ---- items and the Path to Prayer panel
            int x = 0;
            stage(ctx, sp, x, ModItems.HOLY_BIBLE);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                int i = 1;
                for (CrossTier t : CrossTier.values()) p.getInventory().setStack(i++, new ItemStack(ModItems.CROSSES.get(t)));
                p.getInventory().setStack(7, new ItemStack(dev.lightoftheworld.block.ModBlocks.CHURCH_ALTAR_ITEM));
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("00_bible_path_to_prayer");
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(4);
            ctx.takeScreenshot("01_bible_front");

            // ---- the Bible
            view(ctx, Perspective.FIRST_PERSON);
            ctx.setScreen(() -> new BibleScreen(0));
            ctx.waitTicks(4);
            ctx.takeScreenshot("02_bible_screen_0");
            ctx.setScreen(() -> new BibleScreen(2));
            ctx.waitTicks(3);
            ctx.takeScreenshot("03_bible_screen_2");
            ctx.setScreen(() -> new BibleScreen(6));
            ctx.waitTicks(3);
            ctx.takeScreenshot("04_bible_screen_6");
            ctx.setScreen(() -> null);

            // ---- the churches
            church(ctx, sp, x += 300, "stone_church", "stone");
            church(ctx, sp, x += 300, "timber_church", "timber");
            church(ctx, sp, x += 300, "desert_church", "desert");
            church(ctx, sp, x += 300, "cathedral", "cathedral");

            // reading in the church (step 1), from the inside of the cathedral
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.getInventory().setStack(0, new ItemStack(ModItems.HOLY_BIBLE));
                p.getInventory().setSelectedSlot(0);
                Faith.onRead(p, 3);
                System.out.println("READ_TEST readInChurch=" + Faith.data(p).readInChurch + " points=" + Faith.data(p).points);
            });
            ctx.waitTicks(20);
            ctx.takeScreenshot("05_read_in_church");

            // ---- a quiet prayer (before your prayers are heard), seen from the front and in first person
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(3);
            pray(sp, null);
            shots(ctx, "06_kneel_front", 16, 40);
            ctx.waitTicks(40);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            sp.getServer().runOnServer(server -> Prayers.forget(player(server)));
            pray(sp, null);
            shots(ctx, "07_kneel_back", 20);
            ctx.waitTicks(60);
            view(ctx, Perspective.FIRST_PERSON);
            pray(sp, null);
            shots(ctx, "08_kneel_first_person", 20);
            ctx.waitTicks(60);

            // ---- the revelation: your prayers are heard
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(3);
            sp.getServer().runOnServer(server -> {
                Faith.data(player(server)).readInChurch = true;
                Faith.revelation(player(server));
            });
            shots(ctx, "09_revelation", 15, 30, 40, 55, 75, 95);
            ctx.waitTicks(30);
            sp.getServer().runOnServer(server -> System.out.println("UNLOCK_TEST unlocked=" + Faith.data(player(server)).unlocked));
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(5);
            ctx.takeScreenshot("10_after_revelation_hud");

            // ---- the prayer menu
            sp.getServer().runOnServer(server -> {
                Faith.set(player(server), 170);
                Prayers.toggleNoCooldown(player(server));
                CrossPowers.toggleNoCooldown(player(server));
            });
            ctx.waitTicks(5);
            ctx.setScreen(PrayerScreen::new);
            ctx.waitTicks(5);
            ctx.takeScreenshot("11_prayer_menu");
            ctx.setScreen(() -> null);

            // ---- answered prayers
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            sp.getServer().runCommand("effect give @a minecraft:poison 30 1");
            ctx.waitTicks(3);
            pray(sp, Prayer.HEALING);
            shots(ctx, "12_healing", 20, 34, 40, 50);
            ctx.waitTicks(20);

            view(ctx, Perspective.THIRD_PERSON_BACK);
            pray(sp, Prayer.BREAD);
            shots(ctx, "13_daily_bread", 36, 50, 70);
            ctx.waitTicks(20);

            pray(sp, Prayer.PROTECTION);
            shots(ctx, "14_protection", 36, 46);
            ctx.waitTicks(30);

            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            mobs(sp, "husk", 3, 6);
            mobs(sp, "skeleton", 2, 7);
            ctx.waitTicks(3);
            pray(sp, Prayer.DELIVERANCE);
            shots(ctx, "15_deliverance", 34, 38, 48);
            ctx.waitTicks(30);

            // harvest: a little farm
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            sp.getServer().runCommand("execute as @a at @s run fill ~-4 ~-1 ~2 ~4 ~-1 ~6 minecraft:farmland");
            sp.getServer().runCommand("execute as @a at @s run fill ~-4 ~ ~2 ~4 ~ ~6 minecraft:wheat");
            sp.getServer().runCommand("execute as @a at @s run setblock ~ ~-1 ~4 minecraft:water");
            sp.getServer().runCommand("execute as @a at @s run setblock ~ ~ ~4 minecraft:air");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(10);
            ctx.takeScreenshot("16_harvest_before");
            pray(sp, Prayer.HARVEST);
            shots(ctx, "16_harvest", 38, 52, 70);

            // walk on water
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            sp.getServer().runCommand("gamemode survival @a");
            sp.getServer().runCommand("execute as @a at @s run fill ~-6 ~-3 ~1 ~6 ~-1 ~12 minecraft:water");
            pray(sp, Prayer.WATER);
            ctx.waitTicks(62);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                System.out.println("WATER_TEST effect=" + p.hasStatusEffect(ModEffects.WATER_WALKING));
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), Math.floor(p.getY()) - 0.05, p.getZ() + 6, Set.of(), 180, 20, false);
            });
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(30);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                System.out.println("WATER_TEST y=" + p.getY() + " touchingWater=" + p.isTouchingWater() + " onGround=" + p.isOnGround());
            });
            ctx.takeScreenshot("17_walk_on_water");
            sp.getServer().runCommand("gamemode creative @a");

            // let there be light
            stage(ctx, sp, x += 300, ModItems.HOLY_BIBLE);
            sp.getServer().runOnServer(server -> Faith.set(player(server), 400));
            sp.getServer().runCommand("time set midnight");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ(), Set.of(), 0, -25, false);
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("18_night");
            pray(sp, Prayer.LIGHT);
            shots(ctx, "18_let_there_be_light", 40, 70, 120);
            sp.getServer().runCommand("time set noon");

            // ---- crosses
            stage(ctx, sp, x += 300, ModItems.WOODEN_CROSS);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(4);
            ctx.takeScreenshot("20_wooden_cross_front");
            for (CrossTier t : CrossTier.values()) {
                give(sp, ModItems.CROSSES.get(t));
                ctx.waitTicks(3);
                ctx.takeScreenshot("21_hold_" + t.name().toLowerCase());
            }
            view(ctx, Perspective.FIRST_PERSON);
            give(sp, ModItems.GOLDEN_CROSS);
            ctx.waitTicks(4);
            ctx.takeScreenshot("22_cross_first_person_hud");

            // Ward with a wooden cross: zombies flee, the skeleton resists
            stage(ctx, sp, x += 300, ModItems.WOODEN_CROSS);
            mobs(sp, "zombie", 3, 5);
            mobs(sp, "skeleton", 1, 5);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(4);
            cross(sp, 0);
            shots(ctx, "23_ward", 5, 9, 20);

            view(ctx, Perspective.THIRD_PERSON_FRONT);
            give(sp, ModItems.IRON_CROSS);
            ctx.waitTicks(30);
            cross(sp, 0);
            shots(ctx, "24_ward_pose_front", 5);

            // Smite with an iron cross
            stage(ctx, sp, x += 300, ModItems.IRON_CROSS);
            mobs(sp, "skeleton", 1, 9);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(4);
            cross(sp, 1);
            shots(ctx, "25_smite", 4, 9, 13, 20);

            // Sanctuary with a golden cross
            stage(ctx, sp, x += 300, ModItems.GOLDEN_CROSS);
            mobs(sp, "spider", 2, 4);
            mobs(sp, "zombie", 2, 3);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(4);
            cross(sp, 2);
            shots(ctx, "26_sanctuary", 8, 16, 40, 80);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY() + 9, p.getZ() - 9, Set.of(), 0, 45, false);
            });
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(6);
            ctx.takeScreenshot("27_sanctuary_from_above");

            // Judgment with a netherite cross and the Holy Cross
            stage(ctx, sp, x += 300, ModItems.NETHERITE_CROSS);
            mobs(sp, "zombie", 4, 9);
            mobs(sp, "skeleton", 3, 12);
            mobs(sp, "creeper", 2, 8);
            mobs(sp, "enderman", 1, 10);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(4);
            cross(sp, 3);
            shots(ctx, "28_judgment", 8, 16, 24, 32, 44);

            stage(ctx, sp, x += 300, ModItems.HOLY_CROSS);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(4);
            cross(sp, 3);
            shots(ctx, "29_holy_judgment_front", 12, 24);
            ctx.waitTicks(40);

            // the Holy Cross saves you from death
            sp.getServer().runCommand("gamemode survival @a");
            ctx.waitTicks(4);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.RESISTANCE);
                p.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.ABSORPTION);
                p.setAbsorptionAmount(0);
                server.getCommandManager().parseAndExecute(server.getCommandSource(), "damage @p 1000 minecraft:generic");
                System.out.println("RESURRECT_TEST alive=" + p.isAlive() + " health=" + p.getHealth());
            });
            shots(ctx, "30_resurrection", 6, 20);
            sp.getServer().runCommand("gamemode creative @a");
            sp.getServer().runOnServer(server -> player(server).addStatusEffect(
                    new StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.REGENERATION, 100, 4)));
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(20);
        }
    }
}

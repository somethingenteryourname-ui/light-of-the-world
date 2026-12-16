package dev.lightoftheworld;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.lightoftheworld.cross.CrossPowers;
import dev.lightoftheworld.faith.Church;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayers;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/**
 * /faith                    - your faith level and your path to prayer
 * /faith church             - are you inside a church? where is the nearest one?
 * /faith add 0-1000         - (cheats) add faith points
 * /faith unlock             - (cheats) learn to pray right away (with the revelation cutscene)
 * /faith reset              - (cheats) start over
 * /faith nocooldown         - (cheats) no cooldowns for prayers and crosses
 */
public final class FaithCommands {

    private FaithCommands() {
    }

    private static void say(ServerCommandSource src, String msg, Formatting f) {
        src.sendFeedback(() -> Text.literal(msg).formatted(f), false);
    }

    private static String check(boolean b) {
        return b ? "[x] " : "[ ] ";
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("faith")
                .executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    Faith.Data d = Faith.data(p);
                    int lvl = Faith.level(p);
                    say(ctx.getSource(), "Faith level " + lvl + " (" + Faith.TITLES[lvl - 1] + "), " + d.points + " points"
                            + (lvl < Faith.MAX_LEVEL ? ", next level at " + Faith.pointsFor(lvl + 1) : ""), Formatting.GOLD);
                    if (d.unlocked) {
                        say(ctx.getSource(), "Your prayers are heard. Press V to pray.", Formatting.YELLOW);
                    } else {
                        say(ctx.getSource(), "The path to prayer:", Formatting.YELLOW);
                        say(ctx.getSource(), check(d.readInChurch) + "Read the Holy Bible inside a church", Formatting.WHITE);
                        say(ctx.getSource(), check(Faith.prayedRecently(p)) + "Pray before you sleep (V)", Formatting.WHITE);
                        say(ctx.getSource(), "[ ] Sleep through the night", Formatting.WHITE);
                    }
                    return 1;
                })
                .then(CommandManager.literal("church").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    ServerWorld w = (ServerWorld) p.getEntityWorld();
                    BlockPos altar = Church.findAltar(w, p.getBlockPos());
                    say(ctx.getSource(), altar != null ? "You are inside a church (altar at " + altar.toShortString() + ")."
                            : "You are not inside a church.", Formatting.YELLOW);
                    BlockPos near = Church.locate(w, p.getBlockPos());
                    if (near != null) {
                        int dist = (int) Math.sqrt(near.getSquaredDistance(p.getBlockPos()));
                        say(ctx.getSource(), "The nearest church is about " + dist + " blocks away (" + near.getX() + ", " + near.getZ() + ").", Formatting.YELLOW);
                    }
                    return 1;
                }))
                .then(CommandManager.literal("add")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.argument("points", IntegerArgumentType.integer(0, 1000)).executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            Faith.add(p, IntegerArgumentType.getInteger(ctx, "points"), "command");
                            return 1;
                        })))
                .then(CommandManager.literal("unlock")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            Faith.data(p).readInChurch = true;
                            Faith.revelation(p);
                            return 1;
                        }))
                .then(CommandManager.literal("reset")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            Faith.reset(ctx.getSource().getPlayerOrThrow());
                            say(ctx.getSource(), "Your faith was reset.", Formatting.YELLOW);
                            return 1;
                        }))
                .then(CommandManager.literal("nocooldown")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            boolean on = CrossPowers.toggleNoCooldown(p);
                            if (on != Prayers.toggleNoCooldown(p)) Prayers.toggleNoCooldown(p);
                            say(ctx.getSource(), "No-cooldown mode " + (on ? "ON" : "OFF"), Formatting.YELLOW);
                            return 1;
                        })));
    }
}

package dev.lightoftheworld;

import dev.lightoftheworld.block.ModBlocks;
import dev.lightoftheworld.cross.CrossPowers;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayers;
import dev.lightoftheworld.fx.FxItems;
import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.item.ModEffects;
import dev.lightoftheworld.item.ModItems;
import dev.lightoftheworld.net.Net;
import dev.lightoftheworld.util.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Light of the World: churches, the Holy Bible, prayer that is really answered, and holy crosses.
 */
public final class LightOfTheWorld implements ModInitializer {

    public static final String MOD_ID = "lightoftheworld";
    public static final Logger LOG = LoggerFactory.getLogger("Light of the World");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Config.load();
        ModEffects.init();
        ModBlocks.init();
        ModItems.init();
        FxItems.init();
        Net.initCommon();
        Net.initServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                FaithCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Faith.tick(server);
            CrossPowers.tick(server);
            Scheduler.tick();
            Vfx.tick();
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> Vfx.onEntityLoad(entity));

        // praying before you sleep
        EntitySleepEvents.START_SLEEPING.register((entity, pos) -> {
            if (entity instanceof ServerPlayerEntity p) Faith.onStartSleeping(p);
        });
        EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
            if (entity instanceof ServerPlayerEntity p) Faith.onStopSleeping(p);
        });

        // the Holy Cross saves you from death (with a long cooldown)
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p) return !CrossPowers.tryResurrection(p);
            return true;
        });
        // defeating unholy mobs with a cross strengthens your faith
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity p) CrossPowers.onKill(p, entity);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(Faith::load);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Faith.onJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Prayers.forget(handler.getPlayer());
            CrossPowers.forget(handler.getPlayer());
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) Prayers.forget(p);
            Faith.save();
            Faith.clear();
            Scheduler.clear();
            Vfx.clearAll();
            CrossPowers.clear();
        });

        LOG.info("Light of the World loaded.");
    }
}

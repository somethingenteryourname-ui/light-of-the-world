package dev.lightoftheworld.faith;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.lightoftheworld.Config;
import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.item.Anim;
import dev.lightoftheworld.item.ModEffects;
import dev.lightoftheworld.net.FaithS2C;
import dev.lightoftheworld.net.Net;
import dev.lightoftheworld.util.Fx;
import dev.lightoftheworld.util.Scheduler;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Your faith and your path to prayer.
 * <p>
 * To learn to pray: (1) read the Holy Bible inside a church, (2) pray before you go to sleep, (3) sleep through the night.
 * When you wake up your prayers are heard (a revelation), and from then on prayers are really answered.
 * <p>
 * Faith grows by reading the Bible each day (more in a church), praying at an altar, praying before sleep,
 * answered prayers and defeating unholy mobs with a cross. Higher faith levels unlock stronger prayers and
 * make crosses stronger. Saved with the world.
 */
public final class Faith {

    public static final int MAX_LEVEL = 5;
    private static final int[] LEVEL_AT = {0, 30, 80, 160, 300};
    public static final String[] TITLES = {"Seeker", "Believer", "Disciple", "Devoted", "Shepherd"};

    /** Saved per player. */
    public static final class Data {
        public int points;
        public boolean unlocked;
        public boolean readInChurch;
        public long dayRead = -1, dayChurchRead = -1, dayAltar = -1, dayRest = -1, dayEvening = -1;
        /** Prayer id -> game time when it can be used again. */
        public Map<String, Long> cooldowns = new HashMap<>();
        /** Game time when the Holy Cross can save you again. */
        public long resurrectionReady;
    }

    private static Map<String, Data> DATA = new HashMap<>();
    private static final Map<UUID, Long> PRAYED_AT = new HashMap<>();
    private static final Set<UUID> SLEPT_AFTER_PRAYER = new HashSet<>();
    private static final Set<UUID> HINTED = new HashSet<>();
    private static Path file;
    private static boolean dirty;
    private static MinecraftServer server;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Faith() {
    }

    // ---------------------------------------------------------------- basics

    public static Data data(ServerPlayerEntity p) {
        return DATA.computeIfAbsent(p.getUuidAsString(), u -> new Data());
    }

    public static void markDirty() {
        dirty = true;
    }

    /** Game time (keeps counting while you sleep, survives restarts). */
    public static long now() {
        return server == null ? 0 : server.getOverworld().getTime();
    }

    /** Which Minecraft day it is (sleeping moves it on). */
    public static long day() {
        return server == null ? 0 : server.getOverworld().getTimeOfDay() / 24000L;
    }

    public static int levelOf(int points) {
        int lvl = 1;
        for (int i = 1; i < LEVEL_AT.length; i++) if (points >= LEVEL_AT[i]) lvl = i + 1;
        return lvl;
    }

    public static int level(ServerPlayerEntity p) {
        return levelOf(data(p).points);
    }

    /** Points needed for a level (1..5). */
    public static int pointsFor(int level) {
        return LEVEL_AT[Math.max(1, Math.min(MAX_LEVEL, level)) - 1];
    }

    /** Crosses get stronger with your faith: +8% per level above 1. */
    public static float crossBonus(ServerPlayerEntity p) {
        return 1f + 0.08f * (level(p) - 1);
    }

    public static boolean canPray(ServerPlayerEntity p) {
        return data(p).unlocked;
    }

    public static void add(ServerPlayerEntity p, int amount, String reason) {
        if (amount <= 0) return;
        Data d = data(p);
        int before = levelOf(d.points);
        d.points = Math.min(9999, d.points + amount);
        int after = levelOf(d.points);
        dirty = true;
        if (reason != null) {
            p.sendMessage(Text.literal("+" + amount + " Faith ").formatted(Formatting.GOLD)
                    .append(Text.literal("(" + reason + ")").formatted(Formatting.YELLOW)), true);
        }
        if (after > before) levelUp(p, after);
        sync(p);
    }

    public static void set(ServerPlayerEntity p, int points) {
        data(p).points = Math.max(0, points);
        dirty = true;
        sync(p);
    }

    private static void levelUp(ServerPlayerEntity p, int level) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d c = p.getEntityPos().add(0, 1.0, 0);
        StringBuilder unlocked = new StringBuilder();
        for (Prayer pr : Prayer.values()) {
            if (pr.level == level) unlocked.append(unlocked.isEmpty() ? "" : ", ").append(pr.title);
        }
        p.sendMessage(Text.literal("Faith level " + level + ": " + TITLES[level - 1] + "!").formatted(Formatting.GOLD, Formatting.BOLD), false);
        if (!unlocked.isEmpty()) {
            p.sendMessage(Text.literal("New prayers: " + unlocked).formatted(Formatting.YELLOW), false);
        }
        p.sendMessage(Text.literal("Your crosses grow stronger.").formatted(Formatting.GRAY), false);
        Fx.sound(w, c, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, 1.1f);
        Fx.sound(w, c, SoundEvents.BLOCK_BELL_USE, 0.8f, 1.4f);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 20;
            Fx.p(w, Fx.dust(0xFFD966, 1.0f), c.add(Math.cos(a) * 0.9, -0.9 + i / 40.0 * 2.4, Math.sin(a) * 0.9), 1, 0.02, 0);
        }
        Fx.p(w, ParticleTypes.END_ROD, c.add(0, 1.2, 0), 16, 0.3, 0.08);
    }

    // ---------------------------------------------------------------- client sync

    public static void sync(ServerPlayerEntity p) {
        if (!ServerPlayNetworking.canSend(p, FaithS2C.ID)) return;
        Data d = data(p);
        int flags = (d.unlocked ? 1 : 0) | (d.readInChurch ? 2 : 0) | (prayedRecently(p) ? 4 : 0);
        StringBuilder cd = new StringBuilder();
        long now = now();
        for (Prayer pr : Prayer.values()) {
            long until = d.cooldowns.getOrDefault(pr.id, 0L);
            int secs = (int) Math.max(0, (until - now + 19) / 20);
            if (!cd.isEmpty()) cd.append(',');
            cd.append(secs);
        }
        ServerPlayNetworking.send(p, new FaithS2C(d.points, flags, cd.toString()));
    }

    public static void onJoin(ServerPlayerEntity p) {
        sync(p);
    }

    // ---------------------------------------------------------------- reading the Bible

    /** The player turned through {@code spreads} double pages of the Bible. */
    public static void onRead(ServerPlayerEntity p, int spreads) {
        if (spreads < 2) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Data d = data(p);
        long day = day();
        BlockPos altar = Church.findAltar(w, p.getBlockPos());
        if (altar != null) {
            if (!d.readInChurch) {
                d.readInChurch = true;
                dirty = true;
                p.sendMessage(Text.literal("You read the Holy Bible inside the church.").formatted(Formatting.GOLD), false);
                if (!d.unlocked) {
                    p.sendMessage(Text.literal("Step 1 of 3 done. Now pray before you go to sleep tonight (V, or sneak + right click the Bible).")
                            .formatted(Formatting.YELLOW), false);
                }
                altarLight(w, altar, p);
                sync(p);
            }
            if (d.dayChurchRead != day) {
                d.dayChurchRead = day;
                d.dayRead = day;
                add(p, 8, "reading the Bible in church");
            }
        } else {
            if (d.dayRead != day) {
                d.dayRead = day;
                add(p, 3, "reading the Bible");
            }
            if (!d.readInChurch && HINTED.add(p.getUuid())) {
                p.sendMessage(Text.literal("To learn to pray, read the Bible inside a church (near its altar).")
                        .formatted(Formatting.GRAY), false);
            }
        }
    }

    /** A soft beam of light falls from the altar's cross toward the reader. */
    private static void altarLight(ServerWorld w, BlockPos altar, ServerPlayerEntity p) {
        Vec3d top = Vec3d.ofCenter(altar).add(0, 1.0, 0);
        Fx.sound(w, top, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.7f);
        Fx.sound(w, top, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        DisplayEntity.ItemDisplayEntity glow = Vfx.glow(w, top.add(0, 0.6, 0), Vfx.Sprite.CROSS, 0xFFE08A, 0.1f, 50);
        Vfx.pulse(null, glow, 1.3f, 8, 30, 10);
        Scheduler.repeat(null, 40, age -> {
            Vec3d to = p.getEntityPos().add(0, 1.2, 0);
            double f = (age % 20) / 20.0;
            Fx.p(w, Fx.dust(0xFFE08A, 0.8f), top.lerp(to, f), 2, 0.05, 0);
            if (age % 4 == 0) Fx.p(w, ParticleTypes.END_ROD, top.add(0, 0.6, 0), 1, 0.15, 0.02);
        });
    }

    // ---------------------------------------------------------------- praying before you sleep

    public static void markPrayed(ServerPlayerEntity p) {
        PRAYED_AT.put(p.getUuid(), now());
        sync(p);
    }

    public static boolean prayedRecently(ServerPlayerEntity p) {
        Long at = PRAYED_AT.get(p.getUuid());
        return at != null && now() - at <= Config.get().prayBeforeSleepSeconds * 20L;
    }

    public static void onStartSleeping(ServerPlayerEntity p) {
        if (prayedRecently(p)) {
            SLEPT_AFTER_PRAYER.add(p.getUuid());
            p.sendMessage(Text.literal("You lie down in peace...").formatted(Formatting.GOLD, Formatting.ITALIC), true);
        } else {
            SLEPT_AFTER_PRAYER.remove(p.getUuid());
        }
    }

    private static boolean isMorning(ServerWorld w) {
        long t = w.getTimeOfDay() % 24000L;
        return t < 3000 || t > 23000;
    }

    public static void onStopSleeping(ServerPlayerEntity p) {
        boolean prayed = SLEPT_AFTER_PRAYER.remove(p.getUuid());
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        if (!isMorning(w)) return;
        Data d = data(p);
        if (!d.unlocked) {
            if (prayed && d.readInChurch) {
                Scheduler.later(p, 25, () -> revelation(p));
            } else if (prayed) {
                p.sendMessage(Text.literal("You prayed before sleeping, but you still need to read the Bible inside a church.")
                        .formatted(Formatting.GRAY), false);
            } else if (d.readInChurch) {
                p.sendMessage(Text.literal("You slept without praying. Pray before you sleep (V, or sneak + right click the Bible).")
                        .formatted(Formatting.GRAY), false);
            }
            return;
        }
        if (prayed && d.dayRest != day()) {
            d.dayRest = day();
            dirty = true;
            p.addStatusEffect(new StatusEffectInstance(ModEffects.BLESSED, 20 * 300, 0, false, true, true));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 20 * 20, 0, false, true, true));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 20 * 300, 0, false, true, true));
            p.sendMessage(Text.literal("You wake up rested and blessed.").formatted(Formatting.GOLD), false);
            add(p, 10, "prayer before sleep");
        }
    }

    // ---------------------------------------------------------------- the revelation (your prayers are heard)

    private static void title(ServerPlayerEntity p, Text title, Text subtitle, int in, int stay, int out) {
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(in, stay, out));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
        p.networkHandler.sendPacket(new TitleS2CPacket(title));
    }

    /**
     * The cutscene when you first learn to pray: you are held still, golden light gathers around you,
     * a pillar of light comes down from the sky onto you, you rise with your arms open while god rays
     * spin behind you and a cross of light shines above your head.
     */
    public static void revelation(ServerPlayerEntity p) {
        Data d = data(p);
        if (d.unlocked) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        final int total = Anim.REVELATION.ticks;
        Prayers.freeze(p, total);
        Net.anim(w, p, Anim.REVELATION, total);
        Vec3d base = p.getEntityPos();
        Fx.sound(w, base, SoundEvents.BLOCK_BEACON_AMBIENT, 1.5f, 0.6f);
        Fx.sound(w, base, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.2f, 0.5f);
        p.sendMessage(Text.literal("Something is happening...").formatted(Formatting.GOLD, Formatting.ITALIC), true);

        DisplayEntity.ItemDisplayEntity sigil = Vfx.sprite(w, base.add(0, 0.03, 0), Vfx.Sprite.SIGIL, 0xFFD966,
                DisplayEntity.BillboardMode.FIXED, 0.1f, total + 10);
        Vfx.next(p, () -> Vfx.scaleTo(sigil, 6f, 30));
        final DisplayEntity.ItemDisplayEntity[] beam = new DisplayEntity.ItemDisplayEntity[2];
        final DisplayEntity.ItemDisplayEntity[] rays = new DisplayEntity.ItemDisplayEntity[1];
        final DisplayEntity.ItemDisplayEntity[] cross = new DisplayEntity.ItemDisplayEntity[1];
        final DisplayEntity.ItemDisplayEntity[] halo = new DisplayEntity.ItemDisplayEntity[1];

        Scheduler.repeat(p, total, age -> {
            Vec3d at = p.getEntityPos();
            Vec3d chest = at.add(0, 1.1, 0);
            // 0-34: golden light gathers, rising from the ground in spirals
            if (age < 34) {
                double f = age / 34.0;
                for (int i = 0; i < 3; i++) {
                    double a = age * 0.35 + i * Math.PI * 2 / 3;
                    double r = 2.6 - f * 1.6;
                    Fx.p(w, Fx.dust(0xFFE08A, 1.1f), at.add(Math.cos(a) * r, f * 2.0, Math.sin(a) * r), 1, 0.02, 0);
                }
                Fx.p(w, ParticleTypes.END_ROD, at.add(Fx.rand(-2.5, 2.5), 0.1, Fx.rand(-2.5, 2.5)), 1, 0, 0.04);
                if (age % 8 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.5f + (float) f);
            }
            // 20: the pillar of light starts to come down from the sky
            if (age == 20) {
                beam[0] = Vfx.sprite(w, at.add(0, 60, 0), Vfx.Sprite.BEAM, 0xFFE9A8, DisplayEntity.BillboardMode.FIXED, 0.01f, total);
                beam[1] = Vfx.sprite(w, at.add(0, 60, 0), Vfx.Sprite.BEAM, 0xFFFFFF, DisplayEntity.BillboardMode.FIXED, 0.01f, total);
                Vfx.next(p, () -> {
                    Vfx.set(beam[0], new Vector3f(), new Quaternionf(), new Vector3f(1.6f, 0.01f, 1.6f), 0);
                    Vfx.set(beam[1], new Vector3f(), new Quaternionf(), new Vector3f(0.6f, 0.01f, 0.6f), 0);
                });
                Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 0.7f);
            }
            if (age > 21 && age <= 34 && beam[0] != null) {
                // grows downward: the middle of the beam drops as it gets longer
                double f = (age - 21) / 13.0;
                double len = 60 * f;
                Vfx.moveTo(beam[0], at.add(0, 60 - len / 2, 0));
                Vfx.moveTo(beam[1], at.add(0, 60 - len / 2, 0));
                Vfx.set(beam[0], new Vector3f(), new Quaternionf(), new Vector3f(1.6f, (float) len, 1.6f), 1);
                Vfx.set(beam[1], new Vector3f(), new Quaternionf(), new Vector3f(0.6f, (float) len, 0.6f), 1);
            }
            // 35: the light reaches you
            if (age == 35) {
                Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.5f, 0.8f);
                Fx.sound(w, at, SoundEvents.BLOCK_BELL_RESONATE, 1.2f, 1.0f);
                Fx.sound(w, at, SoundEvents.ITEM_TOTEM_USE, 0.6f, 1.6f);
                Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 0.6f);
                Fx.shake(w, at, 1.2f, 24);
                Fx.p(w, ParticleTypes.END_ROD, chest, 60, 0.4, 0.25);
                Fx.p(w, ParticleTypes.FIREWORK, chest, 30, 0.3, 0.2);
                Fx.p(w, Fx.dust(0xFFFFFF, 2.5f), chest, 40, 1.2, 0.05);
                DisplayEntity.ItemDisplayEntity flash = Vfx.glow(w, chest, Vfx.Sprite.FLARE, 0xFFF2C0, 0.5f, 14);
                Vfx.next(p, () -> Vfx.scaleTo(flash, 9f, 3));
                Scheduler.later(p, 5, () -> Vfx.scaleTo(flash, 0.01f, 8));
                DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at.add(0, 0.08, 0), Vfx.Sprite.RING, 0xFFE08A,
                        DisplayEntity.BillboardMode.FIXED, 0.5f, 18);
                Vfx.next(p, () -> Vfx.scaleTo(ring, 22f, 16));
                rays[0] = Vfx.glow(w, chest.add(0, 0.3, 0), Vfx.Sprite.RAYS, 0xFFE9A8, 0.2f, total - 35 + 10);
                Vfx.next(p, () -> Vfx.scaleTo(rays[0], 7f, 12));
                cross[0] = Vfx.glow(w, at.add(0, 3.3, 0), Vfx.Sprite.CROSS, 0xFFF4C8, 0.1f, total - 35 + 10);
                Vfx.next(p, () -> Vfx.scaleTo(cross[0], 1.6f, 14));
                halo[0] = Vfx.sprite(w, at.add(0, 2.25, 0), Vfx.Sprite.RING, 0xFFE08A, DisplayEntity.BillboardMode.FIXED, 0.1f, total - 35 + 10);
                Vfx.next(p, () -> Vfx.scaleTo(halo[0], 1.1f, 10));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 22, 0, false, false, false));
                title(p, Text.literal("\u271D").formatted(Formatting.GOLD),
                        Text.literal("Your prayers are heard").formatted(Formatting.YELLOW), 10, 60, 20);
                p.sendMessage(Text.literal("\"Ask, and it shall be given you; seek, and ye shall find.\" - Matthew 7:7")
                        .formatted(Formatting.YELLOW, Formatting.ITALIC), false);
            }
            // 35+: you float in the light, the rays turn slowly behind you
            if (age > 35) {
                if (rays[0] != null && age % 2 == 0) {
                    Vfx.moveTo(rays[0], chest.add(0, 0.3, 0));
                    float s = 7f + (float) Math.sin(age * 0.15) * 0.4f;
                    Vfx.set(rays[0], new Vector3f(), new Quaternionf().rotationZ(age * 0.03f), new Vector3f(s), 2);
                }
                if (cross[0] != null && age % 2 == 0) Vfx.moveTo(cross[0], at.add(0, 3.3 + Math.sin(age * 0.2) * 0.1, 0));
                if (halo[0] != null && age % 2 == 0) Vfx.moveTo(halo[0], at.add(0, 2.25, 0));
                if (beam[0] != null && age % 2 == 0) {
                    Vfx.moveTo(beam[0], at.add(0, 30, 0));
                    Vfx.moveTo(beam[1], at.add(0, 30, 0));
                }
                if (age % 2 == 0) Fx.p(w, Fx.dust(0xFFE08A, 0.9f), at.add(Fx.rand(-1.4, 1.4), Fx.rand(0, 3), Fx.rand(-1.4, 1.4)), 1, 0, 0);
                Fx.p(w, ParticleTypes.END_ROD, at.add(Fx.rand(-0.8, 0.8), Fx.rand(2.5, 6), Fx.rand(-0.8, 0.8)), 1, 0, 0.01);
                if (age % 14 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f + Fx.random().nextFloat() * 0.6f);
            }
            if (age == 60) {
                Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.2f, 1.2f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false, false));
            }
            // 85: everything fades away
            if (age == 85) {
                if (beam[0] != null) {
                    Vfx.set(beam[0], new Vector3f(), new Quaternionf(), new Vector3f(0.01f, 60f, 0.01f), 16);
                    Vfx.set(beam[1], new Vector3f(), new Quaternionf(), new Vector3f(0.01f, 60f, 0.01f), 12);
                }
                Vfx.scaleTo(rays[0], 0.01f, 16);
                Vfx.scaleTo(cross[0], 0.01f, 18);
                Vfx.scaleTo(halo[0], 0.01f, 14);
                Vfx.scaleTo(sigil, 0.01f, 18);
                Fx.sound(w, at, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.0f, 1.4f);
            }
            if (age == total - 1) finishRevelation(p);
        });
    }

    private static void finishRevelation(ServerPlayerEntity p) {
        Data d = data(p);
        if (d.unlocked) return;
        d.unlocked = true;
        dirty = true;
        p.addStatusEffect(new StatusEffectInstance(ModEffects.BLESSED, 20 * 600, 0, false, true, true));
        p.sendMessage(Text.literal("You can now pray, and your prayers will be answered.").formatted(Formatting.GOLD, Formatting.BOLD), false);
        p.sendMessage(Text.literal("Press V (or sneak + right click your Bible) to open your prayers.").formatted(Formatting.YELLOW), false);
        add(p, 20, "your prayers are heard");
        sync(p);
        save();
    }

    /** For testing / commands: unlock without the cutscene. */
    public static void unlockNow(ServerPlayerEntity p) {
        Data d = data(p);
        d.readInChurch = true;
        d.unlocked = true;
        dirty = true;
        sync(p);
    }

    public static void reset(ServerPlayerEntity p) {
        DATA.put(p.getUuidAsString(), new Data());
        PRAYED_AT.remove(p.getUuid());
        dirty = true;
        sync(p);
    }

    // ---------------------------------------------------------------- ticking

    public static void tick(MinecraftServer srv) {
        server = srv;
        long now = now();
        if (now % 10 == 0) {
            // Blessed: undead lose interest in you
            for (ServerPlayerEntity p : srv.getPlayerManager().getPlayerList()) {
                if (!p.hasStatusEffect(ModEffects.BLESSED)) continue;
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                for (MobEntity m : w.getEntitiesByClass(MobEntity.class, new Box(p.getBlockPos()).expand(20),
                        m -> m.getTarget() == p && dev.lightoftheworld.cross.Unholy.isUndead(m))) {
                    m.setTarget(null);
                    Fx.p(w, Fx.dust(0xFFE08A, 0.8f), m.getEntityPos().add(0, m.getHeight() + 0.2, 0), 4, 0.2, 0);
                }
            }
        }
        if (dirty && now % 1200 == 0) save();
    }

    // ---------------------------------------------------------------- saving (one file per world)

    public static void load(MinecraftServer srv) {
        server = srv;
        file = srv.getSavePath(WorldSavePath.ROOT).resolve("lightoftheworld_faith.json");
        DATA = new HashMap<>();
        try {
            if (Files.exists(file)) {
                Type type = new TypeToken<Map<String, Data>>() { }.getType();
                try (Reader r = Files.newBufferedReader(file)) {
                    Map<String, Data> m = GSON.fromJson(r, type);
                    if (m != null) {
                        for (Map.Entry<String, Data> e : m.entrySet()) {
                            Data v = e.getValue();
                            if (v == null) continue;
                            if (v.cooldowns == null) v.cooldowns = new HashMap<>();
                            DATA.put(e.getKey(), v);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            LightOfTheWorld.LOG.warn("Could not read faith data", t);
        }
        dirty = false;
    }

    public static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            try (Writer wr = Files.newBufferedWriter(file)) {
                GSON.toJson(DATA, wr);
            }
            dirty = false;
        } catch (Throwable t) {
            LightOfTheWorld.LOG.warn("Could not save faith data", t);
        }
    }

    public static void clear() {
        DATA = new HashMap<>();
        PRAYED_AT.clear();
        SLEPT_AFTER_PRAYER.clear();
        HINTED.clear();
        file = null;
        server = null;
    }
}

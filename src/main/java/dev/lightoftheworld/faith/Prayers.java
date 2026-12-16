package dev.lightoftheworld.faith;

import dev.lightoftheworld.Config;
import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.cross.Holy;
import dev.lightoftheworld.cross.Unholy;
import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.item.Anim;
import dev.lightoftheworld.item.BibleItem;
import dev.lightoftheworld.item.ModEffects;
import dev.lightoftheworld.net.Net;
import dev.lightoftheworld.util.Fx;
import dev.lightoftheworld.util.Scheduler;
import net.minecraft.block.BlockState;
import net.minecraft.block.CocoaBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Praying: you kneel, fold your hands and bow your head while golden light gathers around you.
 * Once your prayers are heard, a pillar of light comes down onto you and the prayer is answered.
 */
public final class Prayers {

    private static final Identifier FREEZE_SPEED = LightOfTheWorld.id("praying_still");
    private static final Identifier FREEZE_JUMP = LightOfTheWorld.id("praying_still_jump");
    private static final Set<UUID> BUSY = new HashSet<>();
    private static final Set<UUID> NO_COOLDOWN = new HashSet<>();

    /** How long the kneeling takes before the prayer is answered. */
    public static final int ANSWER_AT = 32;
    public static final int RITUAL = 58;

    private Prayers() {
    }

    public static boolean canPray(ServerPlayerEntity p) {
        return Faith.canPray(p);
    }

    public static boolean hasBible(ServerPlayerEntity p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).getItem() instanceof BibleItem) return true;
        }
        return false;
    }

    public static boolean isPraying(ServerPlayerEntity p) {
        return BUSY.contains(p.getUuid());
    }

    public static boolean toggleNoCooldown(ServerPlayerEntity p) {
        if (!NO_COOLDOWN.remove(p.getUuid())) {
            NO_COOLDOWN.add(p.getUuid());
            Faith.data(p).cooldowns.clear();
            Faith.sync(p);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- holding still while you pray

    public static void freeze(ServerPlayerEntity p, int ticks) {
        modifier(p, true);
        Scheduler.later(null, ticks, () -> modifier(p, false));
    }

    private static void modifier(ServerPlayerEntity p, boolean on) {
        EntityAttributeInstance speed = p.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        EntityAttributeInstance jump = p.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (speed != null) {
            speed.removeModifier(FREEZE_SPEED);
            if (on) speed.addTemporaryModifier(new EntityAttributeModifier(FREEZE_SPEED, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (jump != null) {
            jump.removeModifier(FREEZE_JUMP);
            if (on) jump.addTemporaryModifier(new EntityAttributeModifier(FREEZE_JUMP, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static void forget(ServerPlayerEntity p) {
        BUSY.remove(p.getUuid());
        modifier(p, false);
    }

    // ---------------------------------------------------------------- asking to pray

    /** The pray key: {@code index} is a prayer, or -1 for a quiet prayer. */
    public static void request(ServerPlayerEntity p, int index) {
        if (!p.isAlive() || p.isSpectator() || isPraying(p)) return;
        if (!hasBible(p)) {
            p.sendMessage(Text.literal("You need a Holy Bible to pray.").formatted(Formatting.GRAY), true);
            return;
        }
        Faith.Data d = Faith.data(p);
        if (index < 0 || !d.unlocked) {
            quietPrayer(p, null);
            return;
        }
        Prayer prayer = Prayer.byIndex(index);
        if (prayer == null) return;
        if (Faith.level(p) < prayer.level) {
            p.sendMessage(Text.literal(prayer.title + " needs faith level " + prayer.level + " ("
                    + Faith.TITLES[prayer.level - 1] + ").").formatted(Formatting.GRAY), true);
            return;
        }
        long now = Faith.now();
        long until = d.cooldowns.getOrDefault(prayer.id, 0L);
        if (until > now && !NO_COOLDOWN.contains(p.getUuid())) {
            p.sendMessage(Text.literal(prayer.title + ": pray again in " + time((until - now) / 20)).formatted(Formatting.GRAY), true);
            return;
        }
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        if (prayer == Prayer.LIGHT) {
            if (!isOverworld(w)) {
                p.sendMessage(Text.literal("The sun only rises over the Overworld.").formatted(Formatting.GRAY), true);
                return;
            }
            long t = w.getTimeOfDay() % 24000L;
            if (t < 12500 || t > 23400) {
                p.sendMessage(Text.literal("It is already day.").formatted(Formatting.GRAY), true);
                return;
            }
        }
        if (prayer.cooldown > 0 && !NO_COOLDOWN.contains(p.getUuid())) {
            d.cooldowns.put(prayer.id, now + Math.round(prayer.cooldown * 20 * Config.get().cooldownMultiplier));
            Faith.markDirty();
        }
        ritual(p, prayer);
    }

    static String time(long secs) {
        if (secs >= 60) return (secs / 60) + "m " + (secs % 60) + "s";
        return secs + "s";
    }

    // ---------------------------------------------------------------- kneeling

    /** The part every prayer shares: kneel, hands folded, golden motes rise from your hands, a halo appears. */
    private static void kneel(ServerPlayerEntity p, int ticks, int color, boolean answered) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        BUSY.add(p.getUuid());
        freeze(p, ticks);
        Net.anim(w, p, Anim.PRAY, ticks);
        Scheduler.later(null, ticks, () -> BUSY.remove(p.getUuid()));
        Vec3d base = p.getEntityPos();
        Fx.sound(w, base, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 0.6f);
        Fx.sound(w, base, SoundEvents.ITEM_BOOK_PAGE_TURN, 0.8f, 0.8f);
        DisplayEntity.ItemDisplayEntity halo = Vfx.sprite(w, base.add(0, 1.75, 0), Vfx.Sprite.RING, color,
                DisplayEntity.BillboardMode.FIXED, 0.05f, ticks + 4);
        Scheduler.later(p, 6, () -> Vfx.scaleTo(halo, 0.85f, 10));
        Scheduler.later(p, ticks - 8, () -> Vfx.scaleTo(halo, 0.01f, 8));
        DisplayEntity.ItemDisplayEntity gather = answered
                ? Vfx.glow(w, base.add(0, 5.5, 0), Vfx.Sprite.STAR, 0xFFF4C8, 0.05f, ANSWER_AT + 4) : null;
        if (gather != null) Vfx.next(p, () -> Vfx.scaleTo(gather, 1.6f, ANSWER_AT - 4));
        Scheduler.repeat(p, ticks, age -> {
            Vec3d at = p.getEntityPos();
            // hands are in front of the chest while kneeling
            Vec3d look = p.getRotationVec(1f);
            Vec3d hands = at.add(new Vec3d(look.x, 0, look.z).normalize().multiply(0.35)).add(0, 0.85, 0);
            if (age % 2 == 0) Fx.p(w, Fx.dust(color, 0.7f), hands, 1, 0.08, 0);
            if (age % 3 == 0) Fx.vel(w, ParticleTypes.END_ROD, hands.add(Fx.rand(-0.1, 0.1), 0.1, Fx.rand(-0.1, 0.1)), new Vec3d(0, 1, 0), 0.03);
            if (answered && age < ANSWER_AT) {
                double f = age / (double) ANSWER_AT;
                double a = age * 0.4;
                double r = 1.4 - f * 0.8;
                Fx.p(w, Fx.dust(0xFFE08A, 0.9f), at.add(Math.cos(a) * r, 0.2 + f * 2.2, Math.sin(a) * r), 1, 0.02, 0);
                Fx.p(w, Fx.dust(0xFFE08A, 0.9f), at.add(-Math.cos(a) * r, 0.2 + f * 2.2, -Math.sin(a) * r), 1, 0.02, 0);
                if (age % 10 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 0.8f + (float) f);
            }
            if (age % 20 == 10) Fx.sound(w, at, SoundEvents.BLOCK_BEACON_AMBIENT, 0.5f, 1.4f);
        });
    }

    /** The prayer is heard: a pillar of light comes down onto you. */
    private static void answer(ServerPlayerEntity p, int color) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d at = p.getEntityPos();
        Holy.pillar(w, at, color, 1.7f, 50f, 14);
        Holy.burst(w, at, color, 1.0f);
        DisplayEntity.ItemDisplayEntity rays = Vfx.glow(w, at.add(0, 1.1, 0), Vfx.Sprite.RAYS, color, 0.2f, 30);
        Vfx.next(p, () -> Vfx.scaleTo(rays, 4.2f, 8));
        Scheduler.later(p, 14, () -> Vfx.scaleTo(rays, 0.01f, 12));
        Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.2f, 1.25f);
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
        Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0f, 1.2f);
        Fx.p(w, ParticleTypes.END_ROD, at.add(0, 1, 0), 30, 0.5, 0.12);
        Net.kick(p, 0.5f, 8, 0f);
    }

    /** Praying before your prayers are heard (or praying at an altar): quiet, no answer yet. */
    private static void quietPrayer(ServerPlayerEntity p, BlockPos altar) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Faith.Data d = Faith.data(p);
        int ticks = 70;
        kneel(p, ticks, 0xFFE7A0, false);
        p.sendMessage(Text.literal("You bow your head and pray...").formatted(Formatting.GOLD, Formatting.ITALIC), true);
        if (altar != null) {
            Vec3d top = Vec3d.ofCenter(altar).add(0, 0.9, 0);
            Scheduler.later(p, 26, () -> {
                Holy.pillar(w, top.add(0, -0.4, 0), 0xFFE7A0, 0.9f, 40f, 30);
                DisplayEntity.ItemDisplayEntity c = Vfx.glow(w, top.add(0, 0.7, 0), Vfx.Sprite.CROSS, 0xFFE7A0, 0.1f, 50);
                Vfx.pulse(p, c, 1.2f, 8, 26, 10);
                Fx.sound(w, top, SoundEvents.BLOCK_BELL_USE, 1.0f, 1.0f);
                Fx.sound(w, top, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.4f);
            });
        }
        Scheduler.later(p, ticks, () -> {
            Faith.markPrayed(p);
            if (altar != null && d.dayAltar != Faith.day()) {
                d.dayAltar = Faith.day();
                Faith.add(p, 5, "praying at the altar");
            }
            if (d.unlocked) {
                p.addStatusEffect(new StatusEffectInstance(ModEffects.BLESSED, 20 * 120, 0, false, true, true));
                p.sendMessage(Text.literal("Your prayer is heard. If you sleep tonight, you wake up blessed.").formatted(Formatting.GOLD), false);
            } else if (d.readInChurch) {
                p.sendMessage(Text.literal("Your prayer is said. Now go to sleep, and see what the morning brings...").formatted(Formatting.GOLD), false);
            } else {
                p.sendMessage(Text.literal("You prayed quietly. To learn to pray, read the Bible inside a church, then pray before you sleep.")
                        .formatted(Formatting.GRAY), false);
            }
        });
    }

    /** Right click on a Church Altar: kneel facing it and pray. */
    public static void prayAtAltar(ServerPlayerEntity p, BlockPos altar) {
        if (!p.isAlive() || p.isSpectator() || isPraying(p)) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d d = Vec3d.ofCenter(altar).subtract(p.getEyePos());
        float yaw = (float) (MathHelper.atan2(d.z, d.x) * 180 / Math.PI) - 90f;
        p.teleport(w, p.getX(), p.getY(), p.getZ(), java.util.Set.of(), yaw, 20f, false);
        quietPrayer(p, altar);
    }

    // ---------------------------------------------------------------- answered prayers

    private static void ritual(ServerPlayerEntity p, Prayer prayer) {
        kneel(p, RITUAL, prayer.color, true);
        p.sendMessage(Text.literal("\"" + prayer.verse + "\" - " + prayer.reference).formatted(Formatting.YELLOW, Formatting.ITALIC), false);
        Scheduler.later(p, ANSWER_AT, () -> {
            answer(p, prayer.color);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            try {
                switch (prayer) {
                    case EVENING -> evening(p);
                    case HEALING -> healing(p, w);
                    case BREAD -> bread(p, w);
                    case GUIDANCE -> guidance(p, w);
                    case PROTECTION -> protection(p, w);
                    case HARVEST -> harvest(p, w);
                    case STORM -> storm(p, w);
                    case DELIVERANCE -> deliverance(p, w);
                    case WATER -> water(p, w);
                    case LIGHT -> light(p, w);
                }
            } catch (Throwable t) {
                LightOfTheWorld.LOG.error("Prayer failed: " + prayer, t);
            }
        });
        Scheduler.later(p, RITUAL, () -> {
            Faith.markPrayed(p);
            p.addStatusEffect(new StatusEffectInstance(ModEffects.BLESSED, 20 * 60, 0, false, true, true));
            if (prayer != Prayer.EVENING) Faith.add(p, 2, "answered prayer");
            Faith.sync(p);
        });
    }

    private static void evening(ServerPlayerEntity p) {
        Faith.Data d = Faith.data(p);
        p.sendMessage(Text.literal("Now go to sleep. You will wake up rested and blessed.").formatted(Formatting.GOLD), false);
        if (d.dayEvening != Faith.day()) {
            d.dayEvening = Faith.day();
            Faith.add(p, 3, "evening prayer");
        }
    }

    private static void healing(ServerPlayerEntity p, ServerWorld w) {
        p.setHealth(p.getMaxHealth());
        p.extinguish();
        for (var bad : List.of(StatusEffects.POISON, StatusEffects.WITHER, StatusEffects.WEAKNESS, StatusEffects.SLOWNESS,
                StatusEffects.NAUSEA, StatusEffects.BLINDNESS, StatusEffects.DARKNESS, StatusEffects.HUNGER,
                StatusEffects.MINING_FATIGUE, StatusEffects.LEVITATION)) {
            p.removeStatusEffect(bad);
        }
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1, false, true, true));
        Vec3d at = p.getEntityPos();
        Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.6f);
        Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
        Scheduler.repeat(p, 30, age -> {
            Vec3d c = p.getEntityPos();
            double f = age / 30.0;
            for (int i = 0; i < 2; i++) {
                double a = age * 0.45 + i * Math.PI;
                Fx.p(w, Fx.dust(i == 0 ? 0xFF8FA0 : 0xFFE08A, 1.0f), c.add(Math.cos(a) * 0.8, f * 2.2, Math.sin(a) * 0.8), 1, 0.02, 0);
            }
            if (age % 4 == 0) Fx.p(w, ParticleTypes.HEART, c.add(Fx.rand(-0.6, 0.6), 1.0 + f * 1.4, Fx.rand(-0.6, 0.6)), 1, 0, 0);
        });
        p.sendMessage(Text.literal("You are healed.").formatted(Formatting.GOLD), true);
    }

    private static void bread(ServerPlayerEntity p, ServerWorld w) {
        int lvl = Faith.level(p);
        int count = 5 + lvl * 2;
        Vec3d at = p.getEntityPos();
        // manna: soft white flakes drift down, and the bread with them
        Scheduler.repeat(null, 40, age -> {
            for (int i = 0; i < 4; i++) {
                Fx.vel(w, ParticleTypes.END_ROD, at.add(Fx.rand(-3, 3), Fx.rand(4, 8), Fx.rand(-3, 3)), new Vec3d(0, -1, 0), 0.06);
            }
            Fx.p(w, ParticleTypes.WHITE_ASH, at.add(0, 5, 0), 6, 3, 0.01);
        });
        for (int i = 0; i < count; i++) {
            final int n = i;
            Scheduler.later(null, 3 + i * 3, () -> {
                double a = n * 2.4;
                double r = 0.8 + (n % 3) * 0.7;
                Vec3d drop = at.add(Math.cos(a) * r, 6.5, Math.sin(a) * r);
                ItemStack stack = new ItemStack(n == count - 1 && lvl >= 3 ? Items.GOLDEN_CARROT : Items.BREAD);
                ItemEntity item = new ItemEntity(w, drop.x, drop.y, drop.z, stack);
                item.setVelocity(0, -0.02, 0);
                w.spawnEntity(item);
                Fx.p(w, Fx.dust(0xFFF1C9, 1.0f), drop, 6, 0.2, 0.01);
                if (n % 2 == 0) Fx.sound(w, drop, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.6f + n * 0.03f);
            });
        }
        p.sendMessage(Text.literal("Bread falls from heaven.").formatted(Formatting.GOLD), true);
    }

    private static String direction(Vec3d d) {
        double ang = Math.toDegrees(Math.atan2(d.x, -d.z));
        if (ang < 0) ang += 360;
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.round(ang / 45.0) % 8];
    }

    private static void guidance(ServerPlayerEntity p, ServerWorld w) {
        BlockPos church = Church.locate(w, p.getBlockPos());
        if (church == null) {
            p.sendMessage(Text.literal("No church was found anywhere near. Try another place, or build your own church around a Church Altar.")
                    .formatted(Formatting.GRAY), false);
            return;
        }
        Vec3d target = Vec3d.ofCenter(church);
        Vec3d off = target.subtract(p.getEntityPos());
        int dist = (int) Math.sqrt(off.x * off.x + off.z * off.z);
        p.sendMessage(Text.literal("A star appears to guide you. The nearest church is " + dist + " blocks " + direction(off) + ".")
                .formatted(Formatting.GOLD), false);
        // the guiding star floats ahead of you, toward the church, for a minute
        DisplayEntity.ItemDisplayEntity star = Vfx.glow(w, p.getEyePos().add(0, 1.5, 0), Vfx.Sprite.STAR, 0xFFF6D0, 0.1f, 20 * 62);
        DisplayEntity.ItemDisplayEntity glow = Vfx.glow(w, p.getEyePos().add(0, 1.5, 0), Vfx.Sprite.FLARE, 0xBFE6FF, 0.1f, 20 * 62);
        Vfx.next(p, () -> {
            Vfx.scaleTo(star, 1.2f, 10);
            Vfx.scaleTo(glow, 2.2f, 10);
        });
        Scheduler.run(p, age -> {
            Vec3d eye = p.getEyePos();
            Vec3d to = target.subtract(eye);
            Vec3d flat = new Vec3d(to.x, 0, to.z);
            double left = flat.length();
            if (left < 14 || age >= 20 * 60) {
                Vfx.scaleTo(star, 0.01f, 10);
                Vfx.scaleTo(glow, 0.01f, 10);
                Scheduler.later(null, 11, () -> {
                    Vfx.kill(star);
                    Vfx.kill(glow);
                });
                if (left < 14) {
                    p.sendMessage(Text.literal("You have found the church.").formatted(Formatting.GOLD), true);
                    Fx.sound(w, eye, SoundEvents.BLOCK_BELL_USE, 1.0f, 1.4f);
                }
                return true;
            }
            Vec3d dir = flat.normalize();
            Vec3d pos = eye.add(dir.multiply(3.2)).add(0, 1.3 + Math.sin(age * 0.12) * 0.15, 0);
            if (age % 2 == 0) {
                Vfx.moveTo(star, pos);
                Vfx.moveTo(glow, pos);
                Vfx.set(star, new Vector3f(), new Quaternionf().rotationZ(age * 0.06f), new Vector3f(1.2f), 2);
            }
            Fx.p(w, Fx.dust(0xFFF6D0, 0.7f), pos.add(dir.multiply(-0.3)), 1, 0.05, 0);
            if (age % 5 == 0) Fx.p(w, ParticleTypes.END_ROD, pos, 1, 0.1, 0.01);
            if (age % 40 == 0) {
                p.sendMessage(Text.literal("Church: " + (int) left + " blocks " + direction(to)).formatted(Formatting.YELLOW), true);
            }
            return false;
        });
    }

    private static void protection(ServerPlayerEntity p, ServerWorld w) {
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 180, 1, false, true, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 180, 2, false, true, true));
        if (Faith.level(p) >= 4) p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 180, 0, false, true, true));
        Vec3d at = p.getEntityPos();
        Fx.sound(w, at, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, 1.2f, 1.2f);
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.1f);
        // three rings of light rise around you and close into a shield
        for (int i = 0; i < 3; i++) {
            final int n = i;
            DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at.add(0, 0.1, 0), Vfx.Sprite.RING, 0xE8E8FF,
                    DisplayEntity.BillboardMode.FIXED, 3.6f, 40);
            Scheduler.repeat(p, 34, age -> {
                double f = Math.min(1, age / 24.0);
                Vec3d c = p.getEntityPos();
                Vfx.moveTo(ring, c.add(0, 0.1 + f * (0.5 + n * 0.75), 0));
                if (age % 2 == 0) {
                    Vfx.set(ring, new Vector3f(), new Quaternionf().rotationY(age * 0.2f * (n % 2 == 0 ? 1 : -1)),
                            new Vector3f((float) (3.6 - f * 1.4)), 2);
                }
                if (age == 30) Vfx.scaleTo(ring, 0.01f, 6);
            });
        }
        Scheduler.repeat(p, 30, age -> {
            Vec3d c = p.getEntityPos().add(0, 1, 0);
            for (int i = 0; i < 6; i++) {
                double u = Fx.rand(-1, 1), a = Fx.rand(0, Math.PI * 2);
                double s = Math.sqrt(1 - u * u);
                Fx.p(w, Fx.dust(0xE8E8FF, 0.6f), c.add(Math.cos(a) * s * 1.2, u * 1.2, Math.sin(a) * s * 1.2), 1, 0, 0);
            }
        });
        p.sendMessage(Text.literal("You are covered by the armor of God.").formatted(Formatting.GOLD), true);
    }

    private static boolean growable(BlockState s) {
        return s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof SweetBerryBushBlock
                || s.getBlock() instanceof CocoaBlock || s.getBlock() instanceof SaplingBlock;
    }

    private static void harvest(ServerPlayerEntity p, ServerWorld w) {
        Vec3d at = p.getEntityPos();
        BlockPos center = p.getBlockPos();
        int r = 6 + Faith.level(p);
        DisplayEntity.ItemDisplayEntity sigil = Vfx.sprite(w, at.add(0, 0.05, 0), Vfx.Sprite.SIGIL, 0x9CE36B,
                DisplayEntity.BillboardMode.FIXED, 0.5f, 50);
        Vfx.next(p, () -> Vfx.scaleTo(sigil, r * 2f, 24));
        Scheduler.later(null, 34, () -> Vfx.scaleTo(sigil, 0.01f, 14));
        Fx.sound(w, at, SoundEvents.ITEM_BONE_MEAL_USE, 1.2f, 0.8f);
        Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.0f);
        // a wave of life spreads out from you; crops ripen as it passes
        int grown = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int dy = -3; dy <= 3; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState s = w.getBlockState(pos);
                    if (!growable(s)) continue;
                    grown++;
                    int delay = (int) Math.sqrt(dx * dx + dz * dz) * 2;
                    Scheduler.later(null, delay, () -> {
                        for (int i = 0; i < 8; i++) {
                            BlockState st = w.getBlockState(pos);
                            if (!growable(st) || !(st.getBlock() instanceof Fertilizable f)) break;
                            if (!f.isFertilizable(w, pos, st)) break;
                            f.grow(w, w.getRandom(), pos, st);
                        }
                        Fx.p(w, ParticleTypes.HAPPY_VILLAGER, Vec3d.ofCenter(pos), 6, 0.35, 0);
                        Fx.p(w, Fx.dust(0xFFE08A, 0.6f), Vec3d.ofCenter(pos).add(0, 0.4, 0), 2, 0.3, 0);
                    });
                }
            }
        }
        Scheduler.repeat(null, r * 2 + 2, age -> {
            double rr = age / 2.0;
            Fx.ring(w, Fx.dust(0x9CE36B, 1.0f), at.add(0, 0.3, 0), rr, (int) (8 + rr * 6));
        });
        int animals = 0;
        for (AnimalEntity a : w.getEntitiesByClass(AnimalEntity.class, new Box(center).expand(r), a -> !a.isBaby())) {
            if (animals >= 10) break;
            if (a.canEat()) {
                a.lovePlayer(p);
                animals++;
                Fx.p(w, ParticleTypes.HEART, a.getEntityPos().add(0, a.getHeight() + 0.3, 0), 3, 0.3, 0);
            }
        }
        p.sendMessage(Text.literal("The land around you is blessed (" + grown + " plants, " + animals + " animals).").formatted(Formatting.GOLD), true);
    }

    private static void storm(ServerPlayerEntity p, ServerWorld w) {
        boolean wasStorm = w.isRaining() || w.isThundering();
        w.setWeather(24000, 0, false, false);
        Vec3d at = p.getEntityPos();
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f, 0.7f);
        Fx.sound(w, at, SoundEvents.ITEM_TRIDENT_RIPTIDE_3, 0.8f, 0.6f);
        // pillars of light rise all around you and push the clouds away
        for (int i = 0; i < 10; i++) {
            final int n = i;
            Scheduler.later(null, i * 3, () -> {
                double a = n * Math.PI * 2 / 10;
                Vec3d pos = at.add(Math.cos(a) * 9, 0, Math.sin(a) * 9);
                Vec3d g = pos;
                for (int dy = 6; dy > -8; dy--) {
                    if (!w.getBlockState(BlockPos.ofFloored(pos.add(0, dy, 0))).isAir()) {
                        g = pos.add(0, dy + 1, 0);
                        break;
                    }
                }
                Holy.pillar(w, g, 0x9FC9FF, 0.9f, 60f, 20);
                Fx.sound(w, g, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 0.8f + n * 0.08f);
            });
        }
        Scheduler.repeat(null, 40, age -> {
            for (int i = 0; i < 6; i++) {
                double a = Fx.rand(0, Math.PI * 2);
                Vec3d from = at.add(Math.cos(a) * 3, 14 + Fx.rand(0, 6), Math.sin(a) * 3);
                Fx.vel(w, ParticleTypes.CLOUD, from, new Vec3d(Math.cos(a), 0.1, Math.sin(a)), 0.6);
            }
        });
        p.sendMessage(Text.literal(wasStorm ? "The wind ceases, and there is a great calm." : "The skies stay calm and clear.")
                .formatted(Formatting.GOLD), false);
    }

    private static void deliverance(ServerPlayerEntity p, ServerWorld w) {
        Vec3d at = p.getEntityPos();
        float lvl = Faith.level(p);
        Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.5f, 0.7f);
        Fx.sound(w, at, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f, 1.6f);
        Fx.shake(w, at, 1.4f, 20);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Scheduler.later(null, i * 4, () -> {
                DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at.add(0, 0.1 + n * 0.4, 0), Vfx.Sprite.RING, 0xFFF2B0,
                        DisplayEntity.BillboardMode.FIXED, 0.5f, 16);
                Vfx.next(null, () -> Vfx.scaleTo(ring, 32f, 14));
            });
        }
        DisplayEntity.ItemDisplayEntity rays = Vfx.glow(w, at.add(0, 1.2, 0), Vfx.Sprite.RAYS, 0xFFF2B0, 0.3f, 30);
        Vfx.next(p, () -> Vfx.scaleTo(rays, 9f, 6));
        Scheduler.later(p, 14, () -> Vfx.scaleTo(rays, 0.01f, 12));
        Fx.ringOut(w, Fx.dust(0xFFFFFF, 1.6f), at.add(0, 1.0, 0), 0.5, 60, 0.9);
        Fx.ringOut(w, ParticleTypes.END_ROD, at.add(0, 0.5, 0), 0.5, 40, 0.6);
        int k = 0;
        for (LivingEntity e : Holy.around(w, p, at, 15)) {
            if (!Unholy.isUnholy(e)) continue;
            Holy.knockFrom(e, at, 2.0, 0.7);
            Holy.hurt(p, e, 5f + lvl);
            Holy.fear(e, at, 200);
            final LivingEntity t = e;
            Scheduler.later(null, 3 + (k++ % 8) * 2, () -> {
                if (t.isAlive()) Holy.pillar(w, t.getEntityPos(), 0xFFF2B0, 0.8f, 30f, 3);
            });
        }
        p.sendMessage(Text.literal("You are delivered.").formatted(Formatting.GOLD), true);
    }

    private static void water(ServerPlayerEntity p, ServerWorld w) {
        p.addStatusEffect(new StatusEffectInstance(ModEffects.WATER_WALKING, 20 * 90, 0, false, true, true));
        Vec3d at = p.getEntityPos();
        Fx.sound(w, at, SoundEvents.ENTITY_DOLPHIN_PLAY, 1.0f, 1.0f);
        Fx.sound(w, at, SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1.0f, 1.2f);
        DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at.add(0, 0.05, 0), Vfx.Sprite.RING, 0x6FD3FF,
                DisplayEntity.BillboardMode.FIXED, 0.4f, 20);
        Vfx.next(p, () -> Vfx.scaleTo(ring, 8f, 16));
        Fx.p(w, ParticleTypes.SPLASH, at.add(0, 0.2, 0), 60, 1.2, 0.1);
        Fx.p(w, ParticleTypes.BUBBLE_POP, at.add(0, 0.4, 0), 30, 1.0, 0.05);
        p.sendMessage(Text.literal("\"Come.\" You can walk on still water for 90 seconds (sneak to sink).").formatted(Formatting.GOLD), false);
    }

    private static void light(ServerPlayerEntity p, ServerWorld w) {
        ServerWorld over = w.getServer().getOverworld();
        long start = over.getTimeOfDay();
        long target = (start / 24000L + 1) * 24000L + 300L;
        Vec3d at = p.getEntityPos();
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 0.6f);
        Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.5f, 0.6f);
        DisplayEntity.ItemDisplayEntity rays = Vfx.glow(w, at.add(0, 12, 0), Vfx.Sprite.RAYS, 0xFFF6D0, 0.5f, 100);
        Vfx.next(p, () -> Vfx.scaleTo(rays, 30f, 50));
        Scheduler.later(null, 70, () -> Vfx.scaleTo(rays, 0.01f, 25));
        final int dur = 80;
        Scheduler.repeat(null, dur, age -> {
            double f = (age + 1) / (double) dur;
            double e = f * f * (3 - 2 * f);
            over.setTimeOfDay(start + (long) ((target - start) * e));
            if (age % 3 == 0) {
                double a = Fx.rand(0, Math.PI * 2);
                Vec3d g = at.add(Math.cos(a) * Fx.rand(4, 14), 0, Math.sin(a) * Fx.rand(4, 14));
                Fx.column(w, Fx.dust(0xFFF6D0, 1.2f), g, 8, 0.6, 0.1);
            }
            if (age % 16 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.6f + (float) f);
            if (age == dur - 1) {
                Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.5f, 1.2f);
                Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 0.8f);
            }
        });
        for (ServerPlayerEntity other : w.getServer().getPlayerManager().getPlayerList()) {
            other.sendMessage(Text.literal("\"Let there be light: and there was light.\"").formatted(Formatting.GOLD, Formatting.ITALIC), false);
        }
    }

    /** Is this world the overworld? */
    static boolean isOverworld(World w) {
        return w.getRegistryKey() == World.OVERWORLD;
    }
}

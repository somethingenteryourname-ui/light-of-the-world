package dev.lightoftheworld.cross;

import dev.lightoftheworld.Config;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.item.Anim;
import dev.lightoftheworld.net.Net;
import dev.lightoftheworld.util.Fx;
import dev.lightoftheworld.util.Scheduler;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The four cross powers. 0 Ward (right click), 1 Smite (R), 2 Sanctuary (G), 3 Judgment (H).
 * A cross only has the powers of its tier, and only works on the mobs of its tier and weaker tiers (see {@link Unholy}).
 */
public final class CrossPowers {

    public static final String[] NAMES = {"Ward", "Smite", "Sanctuary", "Judgment"};
    /** Base cooldowns in ticks. */
    private static final int[] COOLDOWN = {100, 180, 700, 1000};
    private static final int RESURRECTION_COOLDOWN = 20 * 600;

    private static final Map<UUID, long[]> READY_AT = new HashMap<>();
    private static final Set<UUID> NO_COOLDOWN = new HashSet<>();
    private static final Map<UUID, Long> RESISTED_MSG = new HashMap<>();
    private static long now;

    private CrossPowers() {
    }

    public static long now() {
        return now;
    }

    public static void tick(MinecraftServer server) {
        now++;
        if (now % 20 == 0) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) aura(p);
        }
    }

    public static boolean toggleNoCooldown(ServerPlayerEntity p) {
        if (!NO_COOLDOWN.remove(p.getUuid())) {
            NO_COOLDOWN.add(p.getUuid());
            READY_AT.remove(p.getUuid());
            for (int i = 0; i < 4; i++) Net.cooldown(p, i, 0, 1);
            return true;
        }
        return false;
    }

    public static void forget(ServerPlayerEntity p) {
        READY_AT.remove(p.getUuid());
        RESISTED_MSG.remove(p.getUuid());
    }

    public static void clear() {
        READY_AT.clear();
        RESISTED_MSG.clear();
    }

    /** The cross in your main hand (or off hand). */
    public static CrossItem held(PlayerEntity p) {
        if (p.getMainHandStack().getItem() instanceof CrossItem c) return c;
        if (p.getOffHandStack().getItem() instanceof CrossItem c) return c;
        return null;
    }

    private static Hand heldHand(PlayerEntity p) {
        return p.getMainHandStack().getItem() instanceof CrossItem ? Hand.MAIN_HAND : Hand.OFF_HAND;
    }

    /** From the keys (R / G / H). */
    public static void use(ServerPlayerEntity p, int slot) {
        CrossItem c = held(p);
        if (c == null) return;
        useWith(p, slot, c.tier, heldHand(p));
    }

    public static void useWith(ServerPlayerEntity p, int slot, CrossTier tier, Hand hand) {
        if (slot < 0 || slot > 3 || !p.isAlive() || p.isSpectator()) return;
        if (dev.lightoftheworld.faith.Prayers.isPraying(p)) return;
        if (!tier.has(slot)) {
            p.sendMessage(Text.literal(NAMES[slot] + " needs a " + CrossTier.firstWith(slot).label + " or stronger.").formatted(Formatting.GRAY), true);
            return;
        }
        long[] ready = READY_AT.computeIfAbsent(p.getUuid(), u -> new long[4]);
        if (ready[slot] > now) {
            p.sendMessage(Text.literal(NAMES[slot] + " recharging: " + String.format("%.1fs", (ready[slot] - now) / 20.0)).formatted(Formatting.GRAY), true);
            return;
        }
        float power = tier.power * Faith.crossBonus(p) * (float) Config.get().crossDamageMultiplier;
        switch (slot) {
            case 0 -> ward(p, tier, power);
            case 1 -> smite(p, tier, power);
            case 2 -> sanctuary(p, tier, power);
            default -> judgment(p, tier, power);
        }
        if (!NO_COOLDOWN.contains(p.getUuid())) {
            int ticks = Math.max(10, Math.round(COOLDOWN[slot] * tier.cooldownFactor * (float) Config.get().cooldownMultiplier));
            ready[slot] = now + ticks;
            Net.cooldown(p, slot, ticks, ticks);
        }
        if (!p.isCreative()) {
            ItemStack stack = p.getStackInHand(hand);
            stack.damage(slot == 0 ? 1 : slot == 1 ? 2 : 4, p, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
    }

    private static void resisted(ServerPlayerEntity p, LivingEntity e, CrossTier tier) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Fx.p(w, ParticleTypes.SMOKE, e.getEntityPos().add(0, e.getHeight() / 2, 0), 8, 0.3, 0.02);
        Long last = RESISTED_MSG.get(p.getUuid());
        if (last != null && now - last < 60) return;
        RESISTED_MSG.put(p.getUuid(), now);
        CrossTier need = Unholy.needs(e);
        if (need == null) return;
        p.sendMessage(Text.literal("Your " + tier.label + " is too weak for the ").formatted(Formatting.GRAY)
                .append(Unholy.name(e).copy().formatted(Formatting.WHITE))
                .append(Text.literal(" (needs a " + need.label + ").").formatted(Formatting.GRAY)), true);
    }

    private static Vec3d flat(Vec3d v) {
        Vec3d f = new Vec3d(v.x, 0, v.z);
        return f.lengthSquared() < 1e-6 ? new Vec3d(0, 0, 1) : f.normalize();
    }

    // ---------------------------------------------------------------- Ward

    /**
     * Ward: you thrust the cross forward and up. A glowing cross of light flares in front of you,
     * a ring of light rushes out, and every unholy mob in front of you (that this cross works on)
     * is burned, thrown back and flees in fear.
     */
    private static void ward(ServerPlayerEntity p, CrossTier tier, float power) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Net.anim(w, p, Anim.WARD);
        Net.kick(p, 0.3f, 6, 2.5f);
        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVec(1f);
        Vec3d front = eye.add(look.multiply(1.6)).add(0, 0.1, 0);
        Fx.sound(w, eye, SoundEvents.BLOCK_BELL_USE, 1.0f, 1.7f);
        Fx.sound(w, eye, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.9f);
        Fx.sound(w, eye, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
        Scheduler.later(p, 3, () -> {
            DisplayEntity.ItemDisplayEntity glow = Vfx.glow(w, front, Vfx.Sprite.FLARE, tier.color, 0.2f, 18);
            DisplayEntity.ItemDisplayEntity cross = Vfx.glow(w, front, Vfx.Sprite.CROSS, tier.accent, 0.2f, 18);
            Vfx.next(p, () -> {
                Vfx.scaleTo(glow, 3.2f, 3);
                Vfx.scaleTo(cross, 1.7f, 3);
            });
            Scheduler.later(p, 9, () -> {
                Vfx.scaleTo(glow, 0.01f, 6);
                Vfx.scaleTo(cross, 0.01f, 6);
            });
            DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, p.getEntityPos().add(0, 0.08, 0), Vfx.Sprite.RING, tier.color,
                    DisplayEntity.BillboardMode.FIXED, 0.5f, 14);
            Vfx.next(p, () -> Vfx.scaleTo(ring, (float) tier.reach * 2.4f, 10));
            Fx.p(w, ParticleTypes.END_ROD, front, 16, 0.25, 0.1);
            Fx.p(w, Fx.dust(tier.color, 1.4f), front, 20, 0.5, 0.02);
            // a cone of light flies forward
            Vec3d fl = flat(look);
            for (int i = 0; i < 30; i++) {
                Vec3d dir = fl.add(Fx.rand(-0.5, 0.5), Fx.rand(-0.15, 0.35), Fx.rand(-0.5, 0.5)).normalize();
                Fx.vel(w, Fx.dust(tier.accent, 1.0f), front, dir, 0.7);
            }
            Vec3d at = p.getEntityPos();
            boolean hitAny = false;
            for (LivingEntity e : Holy.around(w, p, at.add(0, 1, 0), tier.reach)) {
                if (!Unholy.isUnholy(e)) continue;
                Vec3d to = e.getEntityPos().subtract(at);
                boolean inFront = flat(to).dotProduct(fl) > -0.1 || to.length() < 2.5;
                if (!inFront) continue;
                if (!Unholy.affects(tier, e)) {
                    resisted(p, e, tier);
                    continue;
                }
                Holy.hurt(p, e, 3f * power);
                Holy.knockFrom(e, at, 1.0 + 0.18 * tier.ordinal(), 0.35);
                Holy.fear(e, at, 90 + 15 * tier.ordinal());
                Fx.p(w, ParticleTypes.END_ROD, e.getEntityPos().add(0, e.getHeight() / 2, 0), 6, 0.3, 0.05);
                hitAny = true;
            }
            if (hitAny) Fx.sound(w, at, SoundEvents.ENTITY_BLAZE_SHOOT, 0.5f, 1.8f);
        });
    }

    // ---------------------------------------------------------------- Smite

    /** Smite: point the cross; a pillar of light comes down from the sky on the mob (or spot) you look at. */
    private static void smite(ServerPlayerEntity p, CrossTier tier, float power) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Net.anim(w, p, Anim.SMITE);
        LivingEntity target = Holy.lookTarget(p, 32 + tier.ordinal() * 4);
        Vec3d at = target != null ? target.getEntityPos() : Holy.lookPoint(p, 32 + tier.ordinal() * 4);
        if (target != null && Unholy.isUnholy(target) && !Unholy.affects(tier, target)) resisted(p, target, tier);
        // a mark of light appears where it will strike
        DisplayEntity.ItemDisplayEntity mark = Vfx.sprite(w, at.add(0, 0.06, 0), Vfx.Sprite.SIGIL, tier.color,
                DisplayEntity.BillboardMode.FIXED, 0.2f, 14);
        Vfx.next(p, () -> Vfx.scaleTo(mark, 3.2f, 6));
        Scheduler.later(p, 8, () -> Vfx.scaleTo(mark, 0.01f, 5));
        Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0f, 1.6f);
        Vec3d hand = p.getEyePos().add(p.getRotationVec(1f).multiply(0.8)).add(0, -0.2, 0);
        Fx.line(w, Fx.dust(tier.accent, 0.6f), hand, at.add(0, 0.5, 0), 0.6, 1, 0.03);
        Scheduler.later(p, 7, () -> {
            Vec3d hitAt = target != null && target.isAlive() ? target.getEntityPos() : at;
            Holy.strike(w, p, hitAt, tier.color, 8f * power, tier, 2.6);
        });
    }

    // ---------------------------------------------------------------- Sanctuary

    /**
     * Sanctuary: you plant the cross into the ground. A circle of light with a glowing seal opens around
     * you, pillars of light rise on its edge and a cross of light floats above. Unholy mobs (that this cross
     * works on) can't get in and burn at the edge; you and your friends inside are healed.
     */
    private static void sanctuary(ServerPlayerEntity p, CrossTier tier, float power) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Net.anim(w, p, Anim.SANCTUARY);
        Vec3d center = p.getEntityPos();
        double r = tier.reach * 0.75;
        int dur = 240 + 60 * Math.max(0, tier.ordinal() - CrossTier.GOLDEN.ordinal());
        Fx.sound(w, center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.8f);
        Scheduler.later(p, 9, () -> {
            Fx.sound(w, center, SoundEvents.BLOCK_ANVIL_LAND, 0.4f, 1.8f);
            Fx.sound(w, center, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2f, 1.3f);
            Fx.sound(w, center, SoundEvents.BLOCK_BELL_USE, 1.2f, 1.0f);
            Fx.shake(w, center, 0.8f, 12);
            Holy.burst(w, center, tier.color, 1.2f);
            DisplayEntity.ItemDisplayEntity sigil = Vfx.sprite(w, center.add(0, 0.05, 0), Vfx.Sprite.SIGIL, tier.color,
                    DisplayEntity.BillboardMode.FIXED, 0.5f, dur + 12);
            DisplayEntity.ItemDisplayEntity edge = Vfx.sprite(w, center.add(0, 0.09, 0), Vfx.Sprite.RING, tier.accent,
                    DisplayEntity.BillboardMode.FIXED, 0.5f, dur + 12);
            DisplayEntity.ItemDisplayEntity cross = Vfx.glow(w, center.add(0, 3.6, 0), Vfx.Sprite.CROSS, tier.accent, 0.1f, dur + 12);
            DisplayEntity.ItemDisplayEntity halo = Vfx.glow(w, center.add(0, 3.6, 0), Vfx.Sprite.FLARE, tier.color, 0.1f, dur + 12);
            Vfx.next(p, () -> {
                Vfx.scaleTo(sigil, (float) r * 2.1f, 10);
                Vfx.scaleTo(edge, (float) r * 2.25f, 10);
                Vfx.scaleTo(cross, 1.5f, 12);
                Vfx.scaleTo(halo, 3.0f, 12);
            });
            int pillars = 6 + tier.ordinal();
            List<DisplayEntity.ItemDisplayEntity> beams = new ArrayList<>();
            for (int i = 0; i < pillars; i++) {
                double a = i * Math.PI * 2 / pillars;
                Vec3d pos = center.add(Math.cos(a) * r, 3.0, Math.sin(a) * r);
                DisplayEntity.ItemDisplayEntity b = Vfx.sprite(w, pos, Vfx.Sprite.BEAM, tier.color, DisplayEntity.BillboardMode.FIXED, 0.01f, dur + 12);
                Vfx.set(b, new Vector3f(), new Quaternionf(), new Vector3f(0.05f, 0.1f, 0.05f), 0);
                beams.add(b);
                final int n = i;
                Scheduler.later(p, 2 + n, () -> Vfx.set(b, new Vector3f(), new Quaternionf(), new Vector3f(0.45f, 6f, 0.45f), 5));
            }
            Scheduler.run(null, age -> {
                if (age % 2 == 0) {
                    Vfx.moveTo(cross, center.add(0, 3.6 + Math.sin(age * 0.1) * 0.2, 0));
                    Vfx.set(sigil, new Vector3f(), new Quaternionf().rotationY(age * 0.01f), new Vector3f((float) r * 2.1f), 2);
                }
                // light motes rise inside, sparks dance on the edge
                if (age % 2 == 0) {
                    Fx.p(w, Fx.dust(tier.color, 0.8f), center.add(Fx.rand(-r, r) * 0.7, Fx.rand(0.1, 2.5), Fx.rand(-r, r) * 0.7), 1, 0, 0);
                    double a = Fx.rand(0, Math.PI * 2);
                    Fx.vel(w, ParticleTypes.END_ROD, center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r), new Vec3d(0, 1, 0), 0.05);
                }
                for (LivingEntity e : Holy.around(w, p, center.add(0, 1, 0), r + 1.2)) {
                    if (e instanceof PlayerEntity pl) {
                        if (age % 40 == 0) pl.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, false, true, true));
                        continue;
                    }
                    if (!Unholy.isUnholy(e)) {
                        if (age % 40 == 0 && e.getHealth() < e.getMaxHealth()) e.heal(2f);
                        continue;
                    }
                    if (!Unholy.affects(tier, e)) continue;
                    Vec3d out = flat(e.getEntityPos().subtract(center));
                    e.setVelocity(out.multiply(0.55).add(0, 0.12, 0));
                    e.velocityDirty = true;
                    if (age % 20 == 0) {
                        Holy.hurt(p, e, 2f * power);
                        Fx.p(w, ParticleTypes.END_ROD, e.getEntityPos().add(0, e.getHeight() / 2, 0), 6, 0.3, 0.05);
                        Fx.sound(w, e.getEntityPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 0.8f, 1.6f);
                    }
                }
                if (age % 60 == 30) Fx.sound(w, center, SoundEvents.BLOCK_BEACON_AMBIENT, 0.8f, 1.3f);
                if (age >= dur) {
                    Vfx.scaleTo(sigil, 0.01f, 10);
                    Vfx.scaleTo(edge, 0.01f, 10);
                    Vfx.scaleTo(cross, 0.01f, 10);
                    Vfx.scaleTo(halo, 0.01f, 10);
                    for (DisplayEntity.ItemDisplayEntity b : beams) {
                        Vfx.set(b, new Vector3f(), new Quaternionf(), new Vector3f(0.01f, 6f, 0.01f), 8);
                    }
                    Fx.sound(w, center, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.0f, 1.3f);
                    return true;
                }
                return false;
            });
        });
        p.sendMessage(Text.literal("Sanctuary: no unholy mob your cross works on can enter.").formatted(Formatting.GOLD), true);
    }

    // ---------------------------------------------------------------- Judgment

    /**
     * Judgment: you rise into the air with both arms raised. A giant cross of light opens in the sky above you
     * with god rays turning behind it, the bell tolls, and pillars of light strike every unholy mob around
     * (that this cross works on), one after another.
     */
    private static void judgment(ServerPlayerEntity p, CrossTier tier, float power) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Net.anim(w, p, Anim.JUDGMENT);
        Vec3d start = p.getEntityPos();
        p.setVelocity(0, 0.75, 0);
        p.velocityDirty = true;
        p.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket(p));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 70, 0, false, false, false));
        Fx.sound(w, start, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 0.8f);
        Fx.sound(w, start, SoundEvents.BLOCK_BELL_USE, 1.6f, 0.6f);
        Fx.p(w, ParticleTypes.CLOUD, start.add(0, 0.2, 0), 20, 0.8, 0.05);
        Vec3d sky = start.add(0, 11, 0);
        DisplayEntity.ItemDisplayEntity rays = Vfx.glow(w, sky, Vfx.Sprite.RAYS, tier.color, 0.2f, 64);
        DisplayEntity.ItemDisplayEntity glow = Vfx.glow(w, sky, Vfx.Sprite.FLARE, tier.color, 0.2f, 64);
        DisplayEntity.ItemDisplayEntity cross = Vfx.glow(w, sky, Vfx.Sprite.CROSS, tier.accent, 0.2f, 64);
        Vfx.next(p, () -> {
            Vfx.scaleTo(rays, 16f, 14);
            Vfx.scaleTo(glow, 11f, 12);
            Vfx.scaleTo(cross, 7f, 12);
        });
        Scheduler.repeat(null, 60, age -> {
            if (age % 2 == 0) Vfx.set(rays, new Vector3f(), new Quaternionf().rotationZ(age * 0.025f), new Vector3f(16f), 2);
            if (age == 12 || age == 24) Fx.sound(w, start, SoundEvents.BLOCK_BELL_USE, 1.6f, 0.6f);
            if (age % 3 == 0) Fx.p(w, Fx.dust(tier.accent, 1.5f), sky.add(Fx.rand(-4, 4), Fx.rand(-4, 4), Fx.rand(-4, 4)), 1, 0, 0);
            if (age == 50) {
                Vfx.scaleTo(rays, 0.01f, 10);
                Vfx.scaleTo(glow, 0.01f, 10);
                Vfx.scaleTo(cross, 0.01f, 10);
            }
        });
        Scheduler.later(p, 18, () -> {
            double r = tier.reach * 2.0;
            Vec3d at = p.getEntityPos();
            List<LivingEntity> targets = new ArrayList<>();
            for (LivingEntity e : Holy.around(w, p, at, r)) {
                if (!Unholy.isUnholy(e)) continue;
                if (!Unholy.affects(tier, e)) {
                    resisted(p, e, tier);
                    continue;
                }
                targets.add(e);
            }
            targets.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(at)));
            int max = Math.min(targets.size(), 12 + tier.ordinal() * 2);
            for (int i = 0; i < max; i++) {
                LivingEntity e = targets.get(i);
                Scheduler.later(null, i * 2, () -> {
                    if (e.isAlive()) Holy.strike(w, p, e.getEntityPos(), tier.color, 12f * power, tier, 1.8);
                });
            }
            if (max == 0) {
                // nothing to judge: the light still comes down around you
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    final Vec3d g = at.add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
                    Scheduler.later(null, i * 2, () -> Holy.pillar(w, ground(w, g), tier.color, 1.0f, 40f, 4));
                }
            }
            Scheduler.later(null, max * 2 + 4, () -> {
                Fx.shake(w, at, 1.6f, 30);
                Fx.sound(w, at, SoundEvents.ITEM_TRIDENT_THUNDER, 1.0f, 1.2f);
            });
        });
        p.sendMessage(Text.literal("Judgment!").formatted(Formatting.GOLD, Formatting.BOLD), true);
    }

    private static Vec3d ground(ServerWorld w, Vec3d at) {
        for (int dy = 4; dy > -8; dy--) {
            BlockPos pos = BlockPos.ofFloored(at.add(0, dy, 0));
            if (w.getBlockState(pos).isAir() && !w.getBlockState(pos.down()).isAir()) return new Vec3d(at.x, pos.getY(), at.z);
        }
        return at;
    }

    // ---------------------------------------------------------------- passives

    /** Diamond, Netherite and Holy Crosses burn unholy mobs (that they work on) that come close. */
    private static void aura(ServerPlayerEntity p) {
        CrossItem c = held(p);
        if (c == null || !c.tier.hasAura() || p.isSpectator()) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        double r = 3.0 + (c.tier.ordinal() - CrossTier.DIAMOND.ordinal());
        float power = c.tier.power * Faith.crossBonus(p) * (float) Config.get().crossDamageMultiplier;
        Vec3d at = p.getEntityPos().add(0, 1, 0);
        for (LivingEntity e : Holy.around(w, p, at, r)) {
            if (!Unholy.affects(c.tier, e)) continue;
            Holy.hurt(p, e, 0.6f * power);
            Fx.line(w, Fx.dust(c.tier.accent, 0.5f), at, e.getEntityPos().add(0, e.getHeight() / 2, 0), 0.4, 1, 0.02);
            Fx.p(w, ParticleTypes.END_ROD, e.getEntityPos().add(0, e.getHeight() / 2, 0), 2, 0.2, 0.02);
        }
        Fx.ring(w, Fx.dust(c.tier.color, 0.5f), p.getEntityPos().add(0, 0.15, 0), r, 18);
    }

    /** Hits with a cross burn the mobs it works on with holy light. */
    public static void onMeleeHit(ServerPlayerEntity p, CrossItem c, LivingEntity target) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d mid = target.getEntityPos().add(0, target.getHeight() / 2, 0);
        if (!Unholy.affects(c.tier, target)) {
            if (Unholy.isUnholy(target)) resisted(p, target, c.tier);
            return;
        }
        float power = c.tier.power * Faith.crossBonus(p) * (float) Config.get().crossDamageMultiplier;
        Scheduler.later(target, 1, () -> Holy.hurt(p, target, 1.5f * power));
        Fx.p(w, ParticleTypes.END_ROD, mid, 8, 0.25, 0.08);
        Fx.p(w, Fx.dust(c.tier.color, 1.0f), mid, 10, 0.3, 0.02);
        Fx.sound(w, mid, SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 1.0f, 1.5f);
    }

    public static void onKill(ServerPlayerEntity p, LivingEntity dead) {
        if (held(p) == null || !Unholy.isUnholy(dead)) return;
        if (Fx.random().nextInt(3) == 0) Faith.add(p, 1, null);
    }

    /**
     * The Holy Cross (held in either hand) saves you from death once every 10 minutes:
     * you are thrown back, then a pillar of light raises you up again with half your health.
     */
    public static boolean tryResurrection(ServerPlayerEntity p) {
        CrossItem c = held(p);
        if (c == null || c.tier != CrossTier.HOLY) return false;
        Faith.Data d = Faith.data(p);
        long time = Faith.now();
        if (d.resurrectionReady > time) return false;
        d.resurrectionReady = time + RESURRECTION_COOLDOWN;
        Faith.markDirty();
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        p.setHealth(p.getMaxHealth() * 0.5f);
        for (var bad : List.of(StatusEffects.POISON, StatusEffects.WITHER, StatusEffects.WEAKNESS, StatusEffects.SLOWNESS,
                StatusEffects.BLINDNESS, StatusEffects.DARKNESS, StatusEffects.HUNGER)) {
            p.removeStatusEffect(bad);
        }
        p.extinguish();
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 2, false, true, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 20 * 60, 2, false, true, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 3, false, true, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 40, 0, false, true, true));
        Net.anim(w, p, Anim.RESURRECTION);
        Vec3d at = p.getEntityPos();
        Holy.pillar(w, at, 0xFFF4C8, 2.2f, 60f, 24);
        Holy.burst(w, at, 0xFFE89A, 2.0f);
        DisplayEntity.ItemDisplayEntity rays = Vfx.glow(w, at.add(0, 1.2, 0), Vfx.Sprite.RAYS, 0xFFE89A, 0.3f, 50);
        DisplayEntity.ItemDisplayEntity cross = Vfx.glow(w, at.add(0, 3.4, 0), Vfx.Sprite.CROSS, 0xFFFFFF, 0.1f, 50);
        Vfx.next(p, () -> {
            Vfx.scaleTo(rays, 8f, 8);
            Vfx.scaleTo(cross, 1.8f, 10);
        });
        Scheduler.later(p, 34, () -> {
            Vfx.scaleTo(rays, 0.01f, 12);
            Vfx.scaleTo(cross, 0.01f, 12);
        });
        Fx.sound(w, at, SoundEvents.ITEM_TOTEM_USE, 1.0f, 0.8f);
        Fx.sound(w, at, SoundEvents.BLOCK_BELL_USE, 1.6f, 0.9f);
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2f, 1.2f);
        Fx.shake(w, at, 1.8f, 24);
        for (LivingEntity e : Holy.around(w, p, at, 10)) {
            if (!Unholy.isUnholy(e)) continue;
            Holy.knockFrom(e, at, 2.2, 0.6);
            Holy.hurt(p, e, 10f);
            Holy.fear(e, at, 160);
        }
        p.sendMessage(Text.literal("\"I am the resurrection, and the life.\" - John 11:25").formatted(Formatting.GOLD, Formatting.ITALIC), false);
        p.sendMessage(Text.literal("The Holy Cross saved you. (It can again in 10 minutes.)").formatted(Formatting.YELLOW), true);
        return true;
    }
}

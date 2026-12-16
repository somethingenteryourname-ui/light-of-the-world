package dev.lightoftheworld.cross;

import dev.lightoftheworld.fx.Vfx;
import dev.lightoftheworld.util.Fx;
import dev.lightoftheworld.util.Scheduler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Holy light: damage, fear, pillars of light from the sky. Shared by the crosses and the prayers. */
public final class Holy {

    private Holy() {
    }

    /** Holy damage credited to the player (XP and loot). Undead take 60% more and catch fire. */
    public static boolean hurt(ServerPlayerEntity p, LivingEntity e, float amount) {
        if (!e.isAlive()) return false;
        ServerWorld w = (ServerWorld) e.getEntityWorld();
        boolean undead = Unholy.isUndead(e);
        e.timeUntilRegen = 0;
        boolean done = e.damage(w, w.getDamageSources().indirectMagic(p, p), undead ? amount * 1.6f : amount);
        if (undead && e.isAlive()) e.setOnFireFor(5f);
        return done;
    }

    /** The mob forgets you and runs away from {@code from} for {@code ticks}. */
    public static void fear(LivingEntity e, Vec3d from, int ticks) {
        if (!(e instanceof MobEntity m)) return;
        Scheduler.run(m, age -> {
            if (age % 8 == 0) {
                m.setTarget(null);
                Vec3d away = m.getEntityPos().subtract(from);
                away = new Vec3d(away.x, 0, away.z);
                if (away.lengthSquared() < 1e-4) away = new Vec3d(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
                Vec3d to = m.getEntityPos().add(away.normalize().multiply(10));
                m.getNavigation().startMovingTo(to.x, to.y, to.z, 1.4);
            }
            if (age % 6 == 0) {
                Fx.p((ServerWorld) m.getEntityWorld(), Fx.dust(0xFFE08A, 0.6f), m.getEntityPos().add(0, m.getHeight() + 0.25, 0), 2, 0.15, 0);
            }
            return age >= ticks;
        });
    }

    public static void push(Entity e, Vec3d v) {
        e.addVelocity(v.x, v.y, v.z);
        e.velocityDirty = true;
    }

    /** Push away from a point, with some lift. */
    public static void knockFrom(Entity e, Vec3d from, double strength, double lift) {
        Vec3d d = e.getEntityPos().subtract(from);
        d = new Vec3d(d.x, 0, d.z);
        if (d.lengthSquared() < 1e-4) d = new Vec3d(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
        push(e, d.normalize().multiply(strength).add(0, lift, 0));
    }

    public static boolean isTarget(LivingEntity e, ServerPlayerEntity p) {
        return e != p && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStandEntity);
    }

    /** Living things near a point (not you). */
    public static List<LivingEntity> around(ServerWorld w, ServerPlayerEntity p, Vec3d center, double r) {
        return w.getEntitiesByClass(LivingEntity.class, Box.of(center, r * 2, r * 2, r * 2),
                e -> isTarget(e, p) && e.getBoundingBox().getCenter().squaredDistanceTo(center) <= r * r);
    }

    /** The mob you are looking at (up to {@code range} blocks, not through walls), or null. */
    public static LivingEntity lookTarget(ServerPlayerEntity p, double range) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d eye = p.getEyePos();
        Vec3d end = eye.add(p.getRotationVec(1f).multiply(range));
        BlockHitResult block = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        double maxD = block.getType() == HitResult.Type.MISS ? range : block.getPos().distanceTo(eye);
        LivingEntity best = null;
        double bestD = maxD;
        Box area = new Box(eye, end).expand(1.5);
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, area, e -> isTarget(e, p))) {
            Optional<Vec3d> hit = e.getBoundingBox().expand(0.6).raycast(eye, end);
            if (hit.isEmpty()) continue;
            double d = hit.get().distanceTo(eye);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    /** Where you are looking: the block you look at, or {@code range} ahead. */
    public static Vec3d lookPoint(ServerPlayerEntity p, double range) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d eye = p.getEyePos();
        Vec3d end = eye.add(p.getRotationVec(1f).multiply(range));
        BlockHitResult block = w.raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, p));
        return block.getType() == HitResult.Type.MISS ? end : block.getPos();
    }

    // ---------------------------------------------------------------- pillars of light

    /**
     * A pillar of light slams down from the sky onto {@code at}: it appears thin, flares wide, then thins away.
     * Everything around the impact is lit up.
     */
    public static void pillar(ServerWorld w, Vec3d at, int color, float width, float height, int hold) {
        Vec3d mid = at.add(0, height / 2, 0);
        int life = 4 + hold + 10;
        DisplayEntity.ItemDisplayEntity outer = Vfx.sprite(w, mid, Vfx.Sprite.BEAM, color, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
        DisplayEntity.ItemDisplayEntity core = Vfx.sprite(w, mid, Vfx.Sprite.BEAM, 0xFFFFFF, DisplayEntity.BillboardMode.FIXED, 0.01f, life);
        Vfx.set(outer, new Vector3f(), new Quaternionf(), new Vector3f(0.05f, height, 0.05f), 0);
        Vfx.set(core, new Vector3f(), new Quaternionf(), new Vector3f(0.02f, height, 0.02f), 0);
        Vfx.next(null, () -> {
            Vfx.set(outer, new Vector3f(), new Quaternionf(), new Vector3f(width, height, width), 3);
            Vfx.set(core, new Vector3f(), new Quaternionf(), new Vector3f(width * 0.4f, height, width * 0.4f), 3);
        });
        Scheduler.later(null, 4 + hold, () -> {
            Vfx.set(outer, new Vector3f(), new Quaternionf(), new Vector3f(0.01f, height, 0.01f), 9);
            Vfx.set(core, new Vector3f(), new Quaternionf(), new Vector3f(0.01f, height, 0.01f), 6);
        });
    }

    /** A flash of light with an expanding ring on the ground. */
    public static void burst(ServerWorld w, Vec3d at, int color, float size) {
        DisplayEntity.ItemDisplayEntity flare = Vfx.glow(w, at.add(0, 0.6, 0), Vfx.Sprite.FLARE, color, 0.3f, 16);
        Vfx.next(null, () -> Vfx.scaleTo(flare, size * 1.6f, 3));
        Scheduler.later(null, 5, () -> Vfx.scaleTo(flare, 0.01f, 9));
        DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at.add(0, 0.06, 0), Vfx.Sprite.RING, color, DisplayEntity.BillboardMode.FIXED, 0.3f, 16);
        Vfx.next(null, () -> Vfx.scaleTo(ring, size * 3.2f, 12));
        Fx.p(w, ParticleTypes.END_ROD, at.add(0, 0.5, 0), (int) (10 * size), 0.2, 0.12);
        Fx.p(w, Fx.dust(color, 1.6f), at.add(0, 0.6, 0), (int) (18 * size), size * 0.5, 0.02);
        Fx.ringOut(w, Fx.dust(0xFFFFFF, 1.0f), at.add(0, 0.15, 0), 0.4, 24, 0.35 * size);
    }

    /**
     * Smite: a pillar of light strikes {@code at}. Hits every mob near it that {@code tier} works on
     * (or every unholy mob when {@code tier} is null). Returns the mobs it hit.
     */
    public static List<LivingEntity> strike(ServerWorld w, ServerPlayerEntity p, Vec3d at, int color, float damage,
                                            CrossTier tier, double radius) {
        pillar(w, at, color, 1.5f, 40f, 5);
        burst(w, at, color, 1.2f);
        Fx.sound(w, at, SoundEvents.ITEM_TRIDENT_THUNDER, 0.7f, 1.7f);
        Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2f, 2.0f);
        Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 1.4f);
        Fx.shake(w, at, 0.9f, 16);
        Fx.column(w, Fx.dust(0xFFFFFF, 1.4f), at, 12, 0.5, 0.15);
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity e : around(w, p, at.add(0, 0.8, 0), radius)) {
            boolean ok = tier == null ? Unholy.isUnholy(e) : Unholy.affects(tier, e);
            if (!ok) continue;
            hurt(p, e, damage);
            knockFrom(e, at, 0.4, 0.3);
            Fx.p(w, ParticleTypes.END_ROD, e.getEntityPos().add(0, e.getHeight() / 2, 0), 8, 0.3, 0.06);
            hit.add(e);
        }
        return hit;
    }
}

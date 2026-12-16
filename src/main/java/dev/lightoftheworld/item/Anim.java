package dev.lightoftheworld.item;

/** Body animations, played on the client for whoever prays or uses a cross (sent by id, with a length). */
public enum Anim {
    /** kneel, fold your hands and bow your head */
    PRAY(60),
    /** the moment your prayers are first heard: rise, arms open to the sky, head lifted */
    REVELATION(110),
    /** thrust the cross forward and up, the other hand raised to shield */
    WARD(16),
    /** point the cross at the target, then thrust it at the sky */
    SMITE(22),
    /** raise the cross, plant it in the ground, open your arms */
    SANCTUARY(28),
    /** both arms raised high to the heavens */
    JUDGMENT(56),
    /** saved from death: thrown back, then rising again */
    RESURRECTION(50);

    /** Default length in ticks. */
    public final int ticks;

    Anim(int ticks) {
        this.ticks = ticks;
    }

    public static Anim byId(int id) {
        Anim[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }

    /** Kneeling animations (the body and camera are lowered). */
    public boolean kneels() {
        return this == PRAY;
    }
}

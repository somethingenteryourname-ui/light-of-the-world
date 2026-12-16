package dev.lightoftheworld;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings, saved in config/lightoftheworld.json. */
public final class Config {

    private static Config INSTANCE = new Config();

    // ---- balance
    /** Multiplies the damage of every cross power. */
    public double crossDamageMultiplier = 1.0;
    /** Multiplies every cooldown (prayers and cross powers). */
    public double cooldownMultiplier = 1.0;
    /** How far (in blocks) from a Church Altar still counts as "inside the church". */
    public int churchRadius = 16;
    /** Praying counts as "before you sleep" if you lie down within this many seconds. */
    public int prayBeforeSleepSeconds = 300;

    // ---- visuals (client)
    public double particleDensity = 1.0;
    public boolean cameraShake = true;
    public boolean bodyAnimations = true;
    public boolean firstPersonAnimations = true;
    /** The camera lowers when you kneel to pray. */
    public boolean kneelCamera = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config get() {
        return INSTANCE;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("lightoftheworld.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) INSTANCE = c;
                }
            }
        } catch (Throwable t) {
            LightOfTheWorld.LOG.warn("Could not read Light of the World settings, using defaults", t);
        }
        save();
    }

    public static void save() {
        try {
            INSTANCE.clamp();
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Throwable t) {
            LightOfTheWorld.LOG.warn("Could not save Light of the World settings", t);
        }
    }

    private void clamp() {
        crossDamageMultiplier = Math.max(0.1, Math.min(10, crossDamageMultiplier));
        cooldownMultiplier = Math.max(0.05, Math.min(5, cooldownMultiplier));
        churchRadius = Math.max(6, Math.min(48, churchRadius));
        prayBeforeSleepSeconds = Math.max(30, Math.min(3600, prayBeforeSleepSeconds));
        particleDensity = Math.max(0.2, Math.min(1, particleDensity));
    }
}

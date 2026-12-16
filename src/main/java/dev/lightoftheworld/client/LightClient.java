package dev.lightoftheworld.client;

import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.cross.CrossItem;
import dev.lightoftheworld.item.Anim;
import dev.lightoftheworld.item.BibleItem;
import dev.lightoftheworld.net.AnimS2C;
import dev.lightoftheworld.net.CooldownS2C;
import dev.lightoftheworld.net.CrossMoveC2S;
import dev.lightoftheworld.net.FaithS2C;
import dev.lightoftheworld.net.PrayC2S;
import dev.lightoftheworld.net.ShakeS2C;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public final class LightClient implements ClientModInitializer {

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(LightOfTheWorld.id("faith"));

    public static KeyBinding pray;
    public static KeyBinding smite;
    public static KeyBinding sanctuary;
    public static KeyBinding judgment;

    @Override
    public void onInitializeClient() {
        pray = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightoftheworld.pray", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY));
        smite = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightoftheworld.smite", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        sanctuary = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightoftheworld.sanctuary", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        judgment = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lightoftheworld.judgment", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));

        BibleItem.openScreen = () -> MinecraftClient.getInstance().setScreen(new BibleScreen());
        BibleItem.prayFromClient = LightClient::prayKey;

        ClientPlayNetworking.registerGlobalReceiver(FaithS2C.ID, (payload, context) ->
                ClientFaith.set(payload.points(), payload.flags(), payload.cooldowns()));
        ClientPlayNetworking.registerGlobalReceiver(AnimS2C.ID, (payload, context) ->
                ClientAnims.start(payload.entityId(), Anim.byId(payload.anim()), payload.ticks()));
        ClientPlayNetworking.registerGlobalReceiver(CooldownS2C.ID, (payload, context) ->
                FaithHud.setCooldown(payload.slot(), payload.ticks(), payload.total()));
        ClientPlayNetworking.registerGlobalReceiver(ShakeS2C.ID, (payload, context) ->
                CameraFx.start(payload.strength(), payload.ticks(), payload.kick()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientAnims.clear();
            ClientFaith.clear();
            FaithHud.clear();
        });

        ClientTickEvents.END_CLIENT_TICK.register(LightClient::onTick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, LightOfTheWorld.id("faith_hud"), FaithHud::render);
    }

    public static boolean hasBible(MinecraftClient mc) {
        if (mc.player == null) return false;
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).getItem() instanceof BibleItem) return true;
        }
        return false;
    }

    /** V: open the prayers (once your prayers are heard), or pray quietly. */
    public static void prayKey() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (!hasBible(mc)) {
            mc.player.sendMessage(Text.literal("You need a Holy Bible to pray.").formatted(Formatting.GRAY), true);
            return;
        }
        if (ClientFaith.unlocked) {
            mc.setScreen(new PrayerScreen());
        } else {
            ClientPlayNetworking.send(new PrayC2S(-1));
        }
    }

    private static void onTick(MinecraftClient client) {
        CameraFx.tick();
        FaithHud.tick();
        boolean free = client.player != null && client.currentScreen == null;
        boolean prayPressed = false;
        while (pray.wasPressed()) prayPressed = true;
        if (prayPressed && free) prayKey();

        KeyBinding[] keys = {smite, sanctuary, judgment};
        boolean holdingCross = free && (client.player.getMainHandStack().getItem() instanceof CrossItem
                || client.player.getOffHandStack().getItem() instanceof CrossItem);
        for (int i = 0; i < 3; i++) {
            boolean pressed = false;
            while (keys[i].wasPressed()) pressed = true;
            if (pressed && holdingCross) ClientPlayNetworking.send(new CrossMoveC2S(i + 1));
        }
    }
}

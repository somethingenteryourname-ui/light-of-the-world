package dev.lightoftheworld.client;

import dev.lightoftheworld.cross.CrossItem;
import dev.lightoftheworld.cross.CrossTier;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.item.BibleItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * A small panel right of the hotbar:
 * while you hold a cross, its four powers and their cooldowns; while you hold the Bible, your path to prayer
 * (before your prayers are heard) or your faith level.
 */
public final class FaithHud {

    static final int[] LEFT = new int[4];
    static final int[] TOTAL = {1, 1, 1, 1};
    private static final String[] NAMES = {"Ward", "Smite", "Sanctuary", "Judgment"};

    private FaithHud() {
    }

    public static void setCooldown(int slot, int ticks, int total) {
        if (slot < 0 || slot > 3) return;
        LEFT[slot] = ticks;
        TOTAL[slot] = Math.max(1, total);
    }

    public static void tick() {
        for (int i = 0; i < 4; i++) if (LEFT[i] > 0) LEFT[i]--;
    }

    public static void clear() {
        for (int i = 0; i < 4; i++) {
            LEFT[i] = 0;
            TOTAL[i] = 1;
        }
    }

    private static String key(KeyBinding k, String fallback) {
        try {
            String s = k.getBoundKeyLocalizedText().getString();
            return s.length() > 4 ? s.substring(0, 4) : s.toUpperCase();
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ItemStack main = mc.player.getMainHandStack(), off = mc.player.getOffHandStack();
        CrossItem cross = main.getItem() instanceof CrossItem c ? c : off.getItem() instanceof CrossItem c2 ? c2 : null;
        boolean bible = main.getItem() instanceof BibleItem || off.getItem() instanceof BibleItem;
        if (cross != null) crossPanel(ctx, mc, cross.tier);
        else if (bible) biblePanel(ctx, mc);
    }

    private static int[] anchor(DrawContext ctx, int w, int rows) {
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int x = sw / 2 + 98, y = sh - rows * 11 - 4;
        if (x + w > sw - 2) {
            x = 4;
            y = 4;
        }
        return new int[]{x, y};
    }

    private static void faithRow(DrawContext ctx, TextRenderer tr, int x, int y, int w) {
        int lvl = ClientFaith.level();
        String s = "Faith " + lvl + " " + Faith.TITLES[lvl - 1];
        ctx.drawText(tr, Text.literal(s), x + 3, y + 1, 0xFFFFD966, true);
        int bx = x + w - 30, bw = 26;
        ctx.fill(bx, y + 3, bx + bw, y + 7, 0xFF1E1E1E);
        ctx.fill(bx, y + 3, bx + Math.round(bw * ClientFaith.progress()), y + 7, 0xFFFFD966);
    }

    private static void crossPanel(DrawContext ctx, MinecraftClient mc, CrossTier tier) {
        TextRenderer tr = mc.textRenderer;
        int w = 140, rows = 5, rowH = 11;
        int[] a = anchor(ctx, w, rows);
        int x = a[0], y = a[1];
        int col = 0xFF000000 | tier.color;
        ctx.fill(x - 2, y - 2, x + w, y + rows * rowH, 0x88000000);
        ctx.fill(x - 2, y - 2, x, y + rows * rowH, col);
        String[] keys = {"RMB", key(LightClient.smite, "R"), key(LightClient.sanctuary, "G"), key(LightClient.judgment, "H")};
        for (int i = 0; i < 4; i++) {
            int ry = y + i * rowH;
            if (!tier.has(i)) {
                String need = CrossTier.firstWith(i).label.replace(" Cross", "") + "+";
                ctx.drawText(tr, Text.literal("[" + keys[i] + "] " + NAMES[i]), x + 3, ry + 1, 0xFF555555, true);
                ctx.drawText(tr, Text.literal(need), x + w - 4 - tr.getWidth(need), ry + 1, 0xFF555555, true);
                continue;
            }
            boolean ready = LEFT[i] <= 0;
            ctx.drawText(tr, Text.literal("[" + keys[i] + "] " + NAMES[i]), x + 3, ry + 1, ready ? 0xFFFFFFFF : 0xFF9A9A9A, true);
            int bx = x + w - 30, bw = 26;
            ctx.fill(bx, ry + 1, bx + bw, ry + 9, 0xFF1E1E1E);
            if (ready) {
                ctx.fill(bx, ry + 1, bx + bw, ry + 9, col);
            } else {
                float f = 1f - LEFT[i] / (float) TOTAL[i];
                ctx.fill(bx, ry + 1, bx + Math.round(bw * f), ry + 9, 0xFF5A5A5A);
                String secs = String.format("%.1f", LEFT[i] / 20f);
                ctx.drawText(tr, Text.literal(secs), bx + (bw - tr.getWidth(secs)) / 2, ry + 1, 0xFFFF9090, true);
            }
        }
        faithRow(ctx, tr, x, y + 4 * rowH, w);
    }

    private static void biblePanel(DrawContext ctx, MinecraftClient mc) {
        TextRenderer tr = mc.textRenderer;
        int rowH = 11;
        if (ClientFaith.unlocked) {
            int w = 140, rows = 2;
            int[] a = anchor(ctx, w, rows);
            int x = a[0], y = a[1];
            ctx.fill(x - 2, y - 2, x + w, y + rows * rowH, 0x88000000);
            ctx.fill(x - 2, y - 2, x, y + rows * rowH, 0xFFFFD966);
            ctx.drawText(tr, Text.literal("[" + key(LightClient.pray, "V") + "] Pray   [RMB] Read"), x + 3, y + 1, 0xFFFFFFFF, true);
            faithRow(ctx, tr, x, y + rowH, w);
            return;
        }
        int w = 170, rows = 4;
        int[] a = anchor(ctx, w, rows);
        int x = a[0], y = a[1];
        ctx.fill(x - 2, y - 2, x + w, y + rows * rowH, 0x88000000);
        ctx.fill(x - 2, y - 2, x, y + rows * rowH, 0xFFFFD966);
        ctx.drawText(tr, Text.literal("The Path to Prayer"), x + 3, y + 1, 0xFFFFD966, true);
        step(ctx, tr, x, y + rowH, ClientFaith.readInChurch, "Read the Bible in a church");
        step(ctx, tr, x, y + 2 * rowH, ClientFaith.prayedRecently, "Pray before you sleep [" + key(LightClient.pray, "V") + "]");
        step(ctx, tr, x, y + 3 * rowH, false, "Sleep through the night");
    }

    private static void step(DrawContext ctx, TextRenderer tr, int x, int y, boolean done, String text) {
        ctx.drawText(tr, Text.literal(done ? "\u2714" : "\u2022"), x + 4, y + 1, done ? 0xFF7CFC7C : 0xFFBBBBBB, true);
        ctx.drawText(tr, Text.literal(text), x + 14, y + 1, done ? 0xFF9AE89A : 0xFFFFFFFF, true);
    }
}

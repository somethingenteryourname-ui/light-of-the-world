package dev.lightoftheworld.client;

import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayer;
import dev.lightoftheworld.net.PrayC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** The prayer menu (V): every prayer, what it does, its verse, and whether you can pray it now. */
public class PrayerScreen extends Screen {

    private static final int COL_W = 168, ROW_H = 24, GAP = 6;
    private final List<ButtonWidget> rows = new ArrayList<>();

    public PrayerScreen() {
        super(Text.literal("Prayer"));
    }

    private int left() {
        return (this.width - (2 * COL_W + GAP)) / 2;
    }

    private int top() {
        return Math.max(46, (this.height - 5 * ROW_H) / 2 + 6);
    }

    @Override
    protected void init() {
        rows.clear();
        Prayer[] all = Prayer.values();
        for (int i = 0; i < all.length; i++) {
            Prayer p = all[i];
            int x = left() + (i % 2) * (COL_W + GAP);
            int y = top() + (i / 2) * ROW_H;
            MutableText tip = Text.literal(p.title).withColor(p.color)
                    .append(Text.literal("\n" + p.description).withColor(0xFFFFFF))
                    .append(Text.literal("\n\n\"" + p.verse + "\"").withColor(0xFFE7A0))
                    .append(Text.literal("\n- " + p.reference).withColor(0xBFA770))
                    .append(Text.literal("\n\nNeeds faith level " + p.level + " (" + Faith.TITLES[p.level - 1] + ")"
                            + (p.cooldown > 0 ? ", can be prayed every " + minutes(p.cooldown) : "")).withColor(0xAAAAAA));
            ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> {
                        ClientPlayNetworking.send(new PrayC2S(p.ordinal()));
                        this.close();
                    })
                    .dimensions(x, y, COL_W, ROW_H - 3)
                    .tooltip(Tooltip.of(tip))
                    .build();
            b.active = available(p);
            rows.add(b);
            addDrawableChild(b);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> close())
                .dimensions(this.width / 2 - 40, Math.min(this.height - 24, top() + 5 * ROW_H + 6), 80, 20).build());
    }

    private static String minutes(int secs) {
        return secs >= 60 ? (secs / 60) + (secs % 60 == 0 ? " min" : " min " + secs % 60 + " s") : secs + " s";
    }

    private static boolean available(Prayer p) {
        return ClientFaith.level() >= p.level && ClientFaith.cooldown(p) <= 0;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // cooldowns run out while the menu is open
        Prayer[] all = Prayer.values();
        for (int i = 0; i < rows.size() && i < all.length; i++) rows.get(i).active = available(all[i]);
        super.render(ctx, mouseX, mouseY, delta);

        int cx = this.width / 2;
        int ty = top() - 40;
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("\u271D  Prayer  \u271D").withColor(0xFFD966), cx, ty, 0xFFFFFFFF);
        int lvl = ClientFaith.level();
        String faith = "Faith level " + lvl + ": " + Faith.TITLES[lvl - 1] + "   (" + ClientFaith.points + " faith)";
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(faith).withColor(0xFFE7A0), cx, ty + 12, 0xFFFFFFFF);
        int bw = 160, bx = cx - bw / 2, by = ty + 24;
        ctx.fill(bx - 1, by - 1, bx + bw + 1, by + 4, 0xFF000000);
        ctx.fill(bx, by, bx + bw, by + 3, 0xFF3A3020);
        ctx.fill(bx, by, bx + Math.round(bw * ClientFaith.progress()), by + 3, 0xFFFFD966);

        for (int i = 0; i < rows.size() && i < all.length; i++) {
            Prayer p = all[i];
            ButtonWidget b = rows.get(i);
            boolean unlocked = lvl >= p.level;
            int cd = ClientFaith.cooldown(p);
            ctx.drawItem(new ItemStack(p.icon()), b.getX() + 3, b.getY() + 2);
            int color = !unlocked ? 0xFF6A6A6A : cd > 0 ? 0xFFA0A0A0 : (0xFF000000 | p.color);
            ctx.drawText(this.textRenderer, Text.literal(p.title), b.getX() + 23, b.getY() + 7, color, true);
            String status = !unlocked ? "Faith " + p.level : cd > 0 ? (cd >= 60 ? (cd / 60) + "m" : cd + "s") : "";
            if (!status.isEmpty()) {
                ctx.drawText(this.textRenderer, Text.literal(status), b.getX() + COL_W - 5 - this.textRenderer.getWidth(status),
                        b.getY() + 7, !unlocked ? 0xFF8A6A6A : 0xFFFF9A9A, true);
            }
        }
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Hover a prayer to read it. Click to kneel and pray.").withColor(0x9A9A9A),
                cx, top() + 5 * ROW_H + 30 > this.height - 10 ? this.height - 10 : top() + 5 * ROW_H + 30, 0xFFFFFFFF);
    }
}

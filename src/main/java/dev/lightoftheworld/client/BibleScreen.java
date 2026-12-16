package dev.lightoftheworld.client;

import dev.lightoftheworld.LightOfTheWorld;
import dev.lightoftheworld.net.ReadBibleC2S;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The open Holy Bible: two parchment pages in a leather cover with gold edges. Turn the pages with the arrows. */
public class BibleScreen extends Screen {

    private static final Identifier TEXTURE = LightOfTheWorld.id("textures/gui/bible.png");
    public static final int W = 340, H = 220;
    private static final int TEX_W = 512, TEX_H = 256;
    private static final int PAGE_W = 136;

    private static int lastSpread = 0;
    private int spread;
    private final Set<Integer> seen = new HashSet<>();
    private int sentSeen;

    public BibleScreen() {
        super(Text.literal("Holy Bible"));
        this.spread = Math.max(0, Math.min(lastSpread, BibleText.spreads() - 1));
    }

    /** For the visual test: open at a given double page. */
    public BibleScreen(int spread) {
        this();
        this.spread = Math.max(0, Math.min(spread, BibleText.spreads() - 1));
    }

    private int left() {
        return (this.width - W) / 2;
    }

    private int top() {
        return Math.max(2, (this.height - H) / 2 - 8);
    }

    @Override
    protected void init() {
        seen.add(spread);
        int x = left(), y = top();
        ButtonWidget prev = ButtonWidget.builder(Text.literal("<"), b -> turn(-1)).dimensions(x + 16, y + H - 24, 20, 16).build();
        ButtonWidget next = ButtonWidget.builder(Text.literal(">"), b -> turn(1)).dimensions(x + W - 36, y + H - 24, 20, 16).build();
        prev.active = spread > 0;
        next.active = spread < BibleText.spreads() - 1;
        addDrawableChild(prev);
        addDrawableChild(next);
        if (y + H + 22 <= this.height) {
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(this.width / 2 - 40, y + H + 2, 80, 20).build());
        }
    }

    private void turn(int dir) {
        int to = Math.max(0, Math.min(BibleText.spreads() - 1, spread + dir));
        if (to == spread) return;
        spread = to;
        lastSpread = to;
        seen.add(to);
        if (this.client != null && this.client.player != null) {
            this.client.player.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0f, 0.9f + (float) Math.random() * 0.2f);
        }
        report();
        clearAndInit();
    }

    /** Tell the server how far you have read (reading inside a church is the first step to prayer). */
    private void report() {
        if (seen.size() >= 2 && seen.size() != sentSeen) {
            sentSeen = seen.size();
            try {
                ClientPlayNetworking.send(new ReadBibleC2S(seen.size()));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void removed() {
        report();
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, left(), top(), 0f, 0f, W, H, TEX_W, TEX_H);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left(), y = top();
        int li = spread * 2;
        drawPage(ctx, li, x + 26, y + 16);
        drawPage(ctx, li + 1, x + W / 2 + 12, y + 16);
    }

    private void drawPage(DrawContext ctx, int index, int px, int py) {
        if (index >= BibleText.PAGES.size()) {
            String amen = "Amen.";
            ctx.drawText(this.textRenderer, Text.literal(amen), px + (PAGE_W - this.textRenderer.getWidth(amen)) / 2, py + 80, 0xFF7A1C1C, false);
            return;
        }
        BibleText.Page page = BibleText.PAGES.get(index);
        Text heading = Text.literal(page.heading());
        int hw = this.textRenderer.getWidth(heading);
        ctx.drawText(this.textRenderer, heading, px + (PAGE_W - hw) / 2, py, 0xFF8E1B1B, false);
        // a thin gold rule under the heading
        ctx.fill(px + 18, py + 11, px + PAGE_W - 18, py + 12, 0xFFC9A24A);
        int ty = py + 17;
        for (String para : page.text().split("\n")) {
            if (para.isEmpty()) {
                ty += 5;
                continue;
            }
            List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(para), PAGE_W);
            for (OrderedText line : lines) {
                if (ty > py + H - 50) break;
                ctx.drawText(this.textRenderer, line, px, ty, 0xFF2E2216, false);
                ty += 10;
            }
        }
        String num = String.valueOf(index + 1);
        ctx.drawText(this.textRenderer, Text.literal(num), px + (PAGE_W - this.textRenderer.getWidth(num)) / 2, py + H - 36, 0xFF8A7656, false);
    }
}

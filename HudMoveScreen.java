package com.donuttracker.screen;

import com.donuttracker.Config;
import com.donuttracker.HudRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Drag a HUD around, scroll the mouse wheel to make it bigger or smaller. target 0 = profit HUD, 1 = giveaway HUD. */
public class HudMoveScreen extends Screen {
    private final Screen parent;
    private final int target;
    private boolean dragging;

    public HudMoveScreen(Screen parent) { this(parent, 0); }

    public HudMoveScreen(Screen parent, int target) {
        super(Text.literal("Move HUD"));
        this.parent = parent;
        this.target = target;
    }

    private int[] size() {
        Config c = Config.get();
        return target == 0 ? HudRenderer.hudSize(client, c) : HudRenderer.giveawaySize(client, c);
    }

    private int posX(int w) {
        Config c = Config.get();
        return target == 0 ? c.hudX : HudRenderer.giveawayX(c, width, w);
    }

    private int posY() {
        Config c = Config.get();
        return target == 0 ? c.hudY : c.giveawayHudY;
    }

    private float scale() {
        Config c = Config.get();
        return target == 0 ? c.hudScale : c.giveawayHudScale;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Config c = Config.get();
        int[] sz = size();
        int x = posX(sz[0]), y = posY();
        if (target == 0) HudRenderer.drawHud(ctx, client, c, x, y);
        else HudRenderer.drawGiveawayHud(ctx, client, c, x, y);
        int col = dragging ? 0xFFFFC107 : 0xFFFFFFFF;
        ctx.fill(x - 1, y - 1, x + sz[0] + 1, y, col);
        ctx.fill(x - 1, y + sz[1], x + sz[0] + 1, y + sz[1] + 1, col);
        ctx.fill(x - 1, y, x, y + sz[1], col);
        ctx.fill(x + sz[0], y, x + sz[0] + 1, y + sz[1], col);
        ctx.drawCenteredTextWithShadow(textRenderer, "Drag to move.  Mouse wheel = bigger / smaller.  ESC when done.", width / 2, height - 36, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, String.format("Size: %.1fx", scale()), width / 2, height - 24, 0xFFFFD966);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int[] sz = size();
        int x = posX(sz[0]), y = posY();
        double mx = click.x(), my = click.y();
        if (click.button() == 0 && mx >= x && mx <= x + sz[0] && my >= y && my <= y + sz[1]) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging) {
            Config c = Config.get();
            int[] sz = size();
            int nx = (int) Math.max(0, Math.min(width - sz[0], posX(sz[0]) + Math.round(dx)));
            int ny = (int) Math.max(0, Math.min(height - sz[1], posY() + Math.round(dy)));
            if (target == 0) { c.hudX = nx; c.hudY = ny; }
            else { c.giveawayHudX = nx; c.giveawayHudY = ny; }
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        Config c = Config.get();
        float d = vertical > 0 ? 0.1f : -0.1f;
        if (target == 0) c.hudScale = clamp(c.hudScale + d);
        else c.giveawayHudScale = clamp(c.giveawayHudScale + d);
        return true;
    }

    private static float clamp(float v) {
        return Math.max(0.3f, Math.min(4.0f, Math.round(v * 10f) / 10f));
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }
}

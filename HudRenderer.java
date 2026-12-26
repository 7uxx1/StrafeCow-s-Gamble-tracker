package com.donuttracker;

import com.donuttracker.giveaway.GameManager;
import com.donuttracker.giveaway.GiveawayManager;
import com.donuttracker.screen.HudMoveScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Uuids;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class HudRenderer {
    private HudRenderer() {}

    public static final String[] THEME_NAMES = {"Gold", "Green", "Cyan", "Pink", "Purple", "White"};
    private static final int[] THEME = {0xFFFFC107, 0xFF55FF55, 0xFF55FFFF, 0xFFFF77CC, 0xFFB388FF, 0xFFFFFFFF};
    public static final String[] MODE_NAMES = {"Session", "Today", "Lifetime"};
    public static final String[] BG_NAMES = {"Dark", "Gradient", "Frosted", "Tinted", "Custom", "None"};
    public static final String[] BORDER_NAMES = {"Bar", "Outline", "None"};
    private static final int GREEN = 0xFF55FF55, RED = 0xFFFF5555, GRAY = 0xFF9A9AA5, GOLD = 0xFFFFD966;
    private static final int BASE = 0x101018;

    private record Popup(String name, double amount, long start) {}
    private record Change(double amount, long start) {}
    private record Line(String text, int color, float scale, int indent, int h, boolean header) {}

    private static final List<Popup> POPUPS = new ArrayList<>();
    private static final List<Change> CHANGES = new ArrayList<>();

    public static void addPopup(String name, double amount) {
        POPUPS.add(new Popup(name, amount, System.currentTimeMillis()));
    }

    public static void addChange(double amount) {
        CHANGES.add(new Change(amount, System.currentTimeMillis()));
        while (CHANGES.size() > 6) CHANGES.remove(0);
    }

    public static void render(DrawContext ctx, RenderTickCounter tc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        Config c = Config.get();
        if (!(mc.currentScreen instanceof HudMoveScreen)) {
            if (c.hudEnabled) {
                drawHud(ctx, mc, c, c.hudX, c.hudY);
                if (c.showChange) drawChanges(ctx, mc, c);
            }
            if (c.giveawayHudEnabled && (GiveawayManager.open || GameManager.running())) {
                int[] sz = giveawaySize(mc, c);
                drawGiveawayHud(ctx, mc, c, giveawayX(c, ctx.getScaledWindowWidth(), sz[0]), c.giveawayHudY);
            }
        }
        drawPopups(ctx, mc, c);
    }

    // ------------------------------------------------------------------ helpers
    private static int accent(Config c) {
        return THEME[Math.floorMod(c.theme, THEME.length)];
    }

    private static String fmt(double v, Config c) {
        return c.fullNumbers ? Money.full(v) : Money.format(Math.abs(v));
    }

    private static String signed(double v, Config c) {
        return (v >= 0 ? "+" : "-") + fmt(Math.abs(v), c);
    }

    private static String duration(long ms) {
        long s = ms / 1000;
        return String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
    }

    private static Line money(String label, double v, Config c) {
        return new Line(label + ": " + signed(v, c), v >= 0 ? GREEN : RED, 0.9f, 0, 10, false);
    }

    private static int blend(int c1, int c2, double t) {
        int r = (int) (((c1 >> 16) & 255) * t + ((c2 >> 16) & 255) * (1 - t));
        int g = (int) (((c1 >> 8) & 255) * t + ((c2 >> 8) & 255) * (1 - t));
        int b = (int) ((c1 & 255) * t + (c2 & 255) * (1 - t));
        return (r << 16) | (g << 8) | b;
    }

    private static int parseHex(String s) {
        try {
            return Integer.parseInt(s.trim().replace("#", ""), 16) & 0xFFFFFF;
        } catch (Exception e) {
            return BASE;
        }
    }

    // ------------------------------------------------------------------ panel drawing (shared by both HUDs)
    private static int[] measure(MinecraftClient mc, List<Line> l) {
        int w = 0, h = 0;
        for (Line ln : l) {
            w = Math.max(w, 7 + ln.indent() + (int) Math.ceil(mc.textRenderer.getWidth(ln.text()) * ln.scale()));
            h += ln.h();
        }
        return new int[]{w + 8, h + 8};
    }

    private static int[] scaled(MinecraftClient mc, List<Line> l, float scale) {
        int[] d = measure(mc, l);
        return new int[]{(int) (d[0] * scale), (int) (d[1] * scale)};
    }

    private static void drawBackground(DrawContext ctx, Config c, int bw, int bh, int accent) {
        int a = (int) (Math.max(0f, Math.min(1f, c.hudBgOpacity)) * 255);
        int acc = accent & 0xFFFFFF;
        switch (c.bgStyle) {
            case 0 -> ctx.fill(0, 0, bw, bh, (a << 24) | BASE);
            case 1 -> ctx.fillGradient(0, 0, bw, bh, (a << 24) | BASE, (a << 24) | blend(acc, BASE, 0.40));
            case 2 -> ctx.fill(0, 0, bw, bh, ((int) (a * 0.6) << 24) | 0x7A8094);
            case 3 -> ctx.fill(0, 0, bw, bh, (a << 24) | blend(acc, BASE, 0.25));
            case 4 -> ctx.fill(0, 0, bw, bh, (a << 24) | parseHex(c.bgCustom));
            default -> { }
        }
    }

    private static void drawBorder(DrawContext ctx, Config c, int bw, int bh, int accent) {
        if (c.borderStyle == 0) {
            ctx.fill(0, 0, 2, bh, accent);
        } else if (c.borderStyle == 1) {
            ctx.fill(0, 0, bw, 1, accent);
            ctx.fill(0, bh - 1, bw, bh, accent);
            ctx.fill(0, 0, 1, bh, accent);
            ctx.fill(bw - 1, 0, bw, bh, accent);
        }
    }

    private static void drawPanel(DrawContext ctx, MinecraftClient mc, Config c, int x, int y, float scale,
                                  List<Line> l, boolean allowHead) {
        int[] d = measure(mc, l);
        int bw = d[0], bh = d[1];
        int accent = accent(c);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate((float) x, (float) y);
        ctx.getMatrices().scale(scale, scale);
        drawBackground(ctx, c, bw, bh, accent);
        drawBorder(ctx, c, bw, bh, accent);

        int ty = 4;
        for (Line ln : l) {
            if (allowHead && ln.header() && c.showHead && mc.player != null) {
                PlayerSkinDrawer.draw(ctx, selfSkin(mc), 7, ty + 1, 12);
            }
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(7f + ln.indent(), ty + (ln.h() - 9 * ln.scale()) / 2f);
            ctx.getMatrices().scale(ln.scale(), ln.scale());
            ctx.drawText(mc.textRenderer, ln.text(), 0, 0, ln.color(), true);
            ctx.getMatrices().popMatrix();
            ty += ln.h();
        }
        ctx.getMatrices().popMatrix();
    }

    private static SkinTextures selfSkin(MinecraftClient mc) {
        UUID id = mc.player.getUuid();
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        PlayerListEntry e = h == null ? null : h.getPlayerListEntry(id);
        return e != null ? e.getSkinTextures() : DefaultSkinHelper.getSkinTextures(id);
    }

    // ------------------------------------------------------------------ profit HUD
    private static List<Line> profitLines(Config c) {
        int mode = Math.floorMod(c.timeMode, 3);
        double[] amt = PaymentTracker.amt(mode);
        int[] cnt = PaymentTracker.cnt(mode);
        double net = 0;
        for (double v : amt) net += v;
        int accent = accent(c);

        List<Line> l = new ArrayList<>();
        if (c.showName || c.showHead) {
            l.add(new Line(c.showName ? c.displayName : "", accent, 1.2f, c.showHead ? 16 : 0, c.showHead ? 14 : 12, true));
        }
        String label = (c.titleText != null && !c.titleText.isBlank())
                ? c.titleText.toUpperCase() : MODE_NAMES[mode].toUpperCase() + " PROFIT";
        long elapsed = System.currentTimeMillis() - PaymentTracker.sessionStart;
        if (mode == 0 && c.showRate) label += "  " + duration(elapsed);
        l.add(new Line(label, GRAY, 0.85f, 0, 9, false));
        l.add(new Line(signed(net, c), net >= 0 ? GREEN : RED, 1.7f, 0, 18, false));
        if (mode == 0 && c.showRate && elapsed >= 60_000) {
            double perHr = net / (elapsed / 3_600_000.0);
            l.add(new Line(signed(perHr, c) + " /hr", perHr >= 0 ? GREEN : RED, 0.85f, 0, 10, false));
        }
        if (c.showBreakdown) {
            l.add(money("Payments", amt[Category.PAY_IN.ordinal()] + amt[Category.PAY_OUT.ordinal()], c));
            l.add(money("Auction", amt[Category.AH_SELL.ordinal()] + amt[Category.AH_BUY.ordinal()], c));
            l.add(money("Orders", amt[Category.ORDER_FILL.ordinal()] + amt[Category.ORDER_PLACE.ordinal()]
                    + amt[Category.ORDER_REFUND.ordinal()], c));
        }
        if (c.showTally) {
            int in = 0, out = 0;
            for (Category k : Category.values()) {
                if (k.income) in += cnt[k.ordinal()]; else out += cnt[k.ordinal()];
            }
            l.add(new Line("In " + in + "   Out " + out, 0xFFBBBBC4, 0.9f, 0, 10, false));
        }
        if (c.showLast && PaymentTracker.lastDesc != null) {
            l.add(new Line("Last: " + signed(PaymentTracker.lastDelta, c) + " " + PaymentTracker.lastDesc,
                    PaymentTracker.lastDelta >= 0 ? GREEN : RED, 0.85f, 0, 10, false));
        }
        return l;
    }

    /** {width, height} in screen pixels, after scaling. */
    public static int[] hudSize(MinecraftClient mc, Config c) {
        return scaled(mc, profitLines(c), c.hudScale);
    }

    public static void drawHud(DrawContext ctx, MinecraftClient mc, Config c, int x, int y) {
        drawPanel(ctx, mc, c, x, y, c.hudScale, profitLines(c), true);
    }

    private static void drawChanges(DrawContext ctx, MinecraftClient mc, Config c) {
        long now = System.currentTimeMillis();
        int[] sz = hudSize(mc, c);
        int x = c.hudX + sz[0] + 6;
        if (x + 70 > ctx.getScaledWindowWidth()) x = Math.max(0, c.hudX - 70);
        int slot = 0;
        Iterator<Change> it = CHANGES.iterator();
        while (it.hasNext()) {
            Change ch = it.next();
            long age = now - ch.start();
            if (age > 2000) { it.remove(); continue; }
            float t = age / 2000f;
            int a = (int) (255 * (1 - t));
            if (a < 8) continue;
            int rgb = ch.amount() >= 0 ? 0x55FF55 : 0xFF5555;
            int y = c.hudY + 6 + slot * 11 - (int) (t * 14);
            ctx.drawText(mc.textRenderer, signed(ch.amount(), c), x, y, (a << 24) | rgb, true);
            slot++;
        }
    }

    // ------------------------------------------------------------------ giveaway HUD
    private static List<Line> giveawayLines(Config c) {
        int accent = accent(c);
        String kw = c.giveawayKeyword;
        List<Line> l = new ArrayList<>();
        l.add(new Line("GIVEAWAY", accent, 1.3f, 0, 14, false));
        l.add(new Line("Type in YouTube / Twitch / TikTok chat:", GRAY, 0.85f, 0, 10, false));
        l.add(new Line(kw, accent, 1.9f, 0, 20, false));
        l.add(new Line("+ your Minecraft username", 0xFFFFFFFF, 1.0f, 0, 11, false));
        l.add(new Line("ex: " + kw + " Steve", GRAY, 0.8f, 0, 9, false));
        if (GiveawayManager.open) {
            l.add(new Line("Entries: " + GiveawayManager.ENTRANTS.size(), GREEN, 1.0f, 0, 11, false));
        } else {
            l.add(new Line("Entries closed  (" + GiveawayManager.ENTRANTS.size() + ")", RED, 1.0f, 0, 11, false));
        }
        if (GameManager.running()) {
            l.add(new Line("Now playing: " + GameManager.selected.label, GOLD, 0.9f, 0, 10, false));
        }
        String w = GameManager.lastWinner;
        if (w != null && !w.isEmpty()) {
            l.add(new Line("Winner: " + w, GOLD, 1.1f, 0, 13, false));
        }
        return l;
    }

    public static int[] giveawaySize(MinecraftClient mc, Config c) {
        return scaled(mc, giveawayLines(c), c.giveawayHudScale);
    }

    public static int giveawayX(Config c, int screenW, int w) {
        return c.giveawayHudX < 0 ? Math.max(0, (screenW - w) / 2) : c.giveawayHudX;
    }

    public static void drawGiveawayHud(DrawContext ctx, MinecraftClient mc, Config c, int x, int y) {
        drawPanel(ctx, mc, c, x, y, c.giveawayHudScale, giveawayLines(c), false);
    }

    // ------------------------------------------------------------------ big payment popups
    private static void drawPopups(DrawContext ctx, MinecraftClient mc, Config c) {
        long now = System.currentTimeMillis();
        long life = (long) (c.popupSeconds * 1000);
        int sw = ctx.getScaledWindowWidth();
        int w = 200, h = 38, idx = 0;
        Iterator<Popup> it = POPUPS.iterator();
        while (it.hasNext()) {
            Popup p = it.next();
            long age = now - p.start();
            if (age > life) { it.remove(); continue; }
            double slideIn = Math.min(1.0, age / 300.0);
            double slideOut = Math.min(1.0, (life - age) / 300.0);
            double t = Math.min(slideIn, slideOut);
            double ease = 1 - Math.pow(1 - t, 3);
            int x = (int) (sw - w - 6 + (1 - ease) * (w + 12));
            int y = 6 + idx * (h + 4);
            ctx.fill(x, y, x + w, y + h, 0xE0101018);
            ctx.fill(x, y, x + w, y + 2, 0xFFFFC107);
            ctx.fill(x, y, x + 2, y + h, 0xFFFFC107);

            PlayerSkinDrawer.draw(ctx, skinFor(mc, p.name()), x + 6, y + 6, 26);
            ctx.drawText(mc.textRenderer, Text.literal(p.name()).formatted(Formatting.BOLD), x + 38, y + 8, 0xFFFFFFFF, true);
            String paid = "paid you ";
            ctx.drawText(mc.textRenderer, paid, x + 38, y + 21, 0xFFAAAAAA, true);
            ctx.drawText(mc.textRenderer, Money.format(p.amount()), x + 38 + mc.textRenderer.getWidth(paid), y + 21, 0xFF55FF55, true);
            idx++;
        }
    }

    private static SkinTextures skinFor(MinecraftClient mc, String name) {
        ClientPlayNetworkHandler h = mc.getNetworkHandler();
        PlayerListEntry e = h == null ? null : h.getPlayerListEntry(name);
        if (e != null) return e.getSkinTextures();
        return DefaultSkinHelper.getSkinTextures(Uuids.getOfflinePlayerUuid(name));
    }
}

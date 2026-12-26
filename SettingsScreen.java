package com.donuttracker.screen;

import com.donuttracker.Config;
import com.donuttracker.HudRenderer;
import com.donuttracker.Money;
import com.donuttracker.PaymentTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

public class SettingsScreen extends Screen {
    private static final String[] TABS = {"HUD", "Look", "Tracking", "Streaming"};
    private final Screen parent;
    private final int page;
    private int nameY = -1, titleY = -1, hexY = -1, minY = -1;

    public SettingsScreen(Screen parent) { this(parent, 0); }

    public SettingsScreen(Screen parent, int page) {
        super(Text.literal("Donut Tracker"));
        this.parent = parent;
        this.page = page;
    }

    private static float stepScale(float v, float d) {
        return Math.max(0.3f, Math.min(4.0f, Math.round((v + d) * 10f) / 10f));
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int cx = width / 2, lx = cx - 155, rx = cx + 5, w = 150, gap = 22;

        for (int i = 0; i < TABS.length; i++) {
            final int target = i;
            ButtonWidget tab = ButtonWidget.builder(Text.literal(TABS[i]), b -> client.setScreen(new SettingsScreen(parent, target)))
                    .dimensions(cx - 156 + i * 79, 20, 75, 20).build();
            tab.active = (i != page);
            addDrawableChild(tab);
        }

        int y = 48;
        if (page == 0) {
            toggle(lx, y, w, "Profit HUD", () -> c.hudEnabled, v -> c.hudEnabled = v);
            cycle(rx, y, w, "Period", () -> HudRenderer.MODE_NAMES[Math.floorMod(c.timeMode, 3)], () -> c.timeMode = (c.timeMode + 1) % 3);
            y += gap;
            toggle(lx, y, w, "Name tag", () -> c.showName, v -> c.showName = v);
            toggle(rx, y, w, "Skin head", () -> c.showHead, v -> c.showHead = v);
            y += gap;
            nameY = y;
            addDrawableChild(field(rx, y, w, c.displayName, 20, s -> c.displayName = s));
            y += gap;
            titleY = y;
            addDrawableChild(field(rx, y, w, c.titleText, 32, s -> c.titleText = s));
            y += gap;
            toggle(lx, y, w, "Breakdown", () -> c.showBreakdown, v -> c.showBreakdown = v);
            toggle(rx, y, w, "Timer & $/hr", () -> c.showRate, v -> c.showRate = v);
            y += gap;
            toggle(lx, y, w, "Live +/- pops", () -> c.showChange, v -> c.showChange = v);
            toggle(rx, y, w, "In/Out tally", () -> c.showTally, v -> c.showTally = v);
            y += gap;
            toggle(lx, y, w, "Last payment", () -> c.showLast, v -> c.showLast = v);
            cycle(rx, y, w, "Numbers", () -> c.fullNumbers ? "Full" : "Short", () -> c.fullNumbers = !c.fullNumbers);
            y += gap;
            addDrawableChild(ButtonWidget.builder(Text.literal("Reset Session"), b -> PaymentTracker.resetSession())
                    .dimensions(lx, y, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Reset Today"), b -> PaymentTracker.resetToday())
                    .dimensions(rx, y, w, 20).build());
            y += gap + 4;
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx - 75, y, 150, 20).build());
        } else if (page == 1) {
            addDrawableChild(new Slider(lx, y, w, "HUD size", 0.3, 4.0, c.hudScale, v -> c.hudScale = (float) v));
            addDrawableChild(ButtonWidget.builder(Text.literal("Smaller"), b -> {
                c.hudScale = stepScale(c.hudScale, -0.1f);
                client.setScreen(new SettingsScreen(parent, page));
            }).dimensions(rx, y, 73, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Bigger"), b -> {
                c.hudScale = stepScale(c.hudScale, 0.1f);
                client.setScreen(new SettingsScreen(parent, page));
            }).dimensions(rx + 77, y, 73, 20).build());
            y += gap;
            cycle(lx, y, w, "Color", () -> HudRenderer.THEME_NAMES[Math.floorMod(c.theme, HudRenderer.THEME_NAMES.length)],
                    () -> c.theme = (c.theme + 1) % HudRenderer.THEME_NAMES.length);
            cycle(rx, y, w, "Background", () -> HudRenderer.BG_NAMES[Math.floorMod(c.bgStyle, HudRenderer.BG_NAMES.length)],
                    () -> c.bgStyle = (c.bgStyle + 1) % HudRenderer.BG_NAMES.length);
            y += gap;
            addDrawableChild(new Slider(lx, y, w, "Opacity", 0.0, 1.0, c.hudBgOpacity, v -> c.hudBgOpacity = (float) v));
            cycle(rx, y, w, "Border", () -> HudRenderer.BORDER_NAMES[Math.floorMod(c.borderStyle, HudRenderer.BORDER_NAMES.length)],
                    () -> c.borderStyle = (c.borderStyle + 1) % HudRenderer.BORDER_NAMES.length);
            y += gap;
            hexY = y;
            addDrawableChild(field(rx, y, w, c.bgCustom, 9, s -> c.bgCustom = s));
            y += gap + 6;
            toggle(lx, y, w, "Giveaway HUD", () -> c.giveawayHudEnabled, v -> c.giveawayHudEnabled = v);
            addDrawableChild(new Slider(rx, y, w, "Giveaway size", 0.3, 4.0, c.giveawayHudScale, v -> c.giveawayHudScale = (float) v));
            y += gap;
            addDrawableChild(ButtonWidget.builder(Text.literal("Move profit HUD..."), b -> client.setScreen(new HudMoveScreen(this, 0)))
                    .dimensions(lx, y, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Move giveaway HUD..."), b -> client.setScreen(new HudMoveScreen(this, 1)))
                    .dimensions(rx, y, w, 20).build());
            y += gap + 4;
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx - 75, y, 150, 20).build());
        } else if (page == 2) {
            toggle(lx, y, w, "Track payments", () -> c.trackPay, v -> c.trackPay = v);
            toggle(rx, y, w, "Track auction", () -> c.trackAuction, v -> c.trackAuction = v);
            y += gap;
            toggle(lx, y, w, "Track orders", () -> c.trackOrders, v -> c.trackOrders = v);
            toggle(rx, y, w, "Big pay popup", () -> c.popupEnabled, v -> c.popupEnabled = v);
            y += gap;
            addDrawableChild(new Slider(lx, y, w, "Popup secs", 2.0, 15.0, c.popupSeconds, v -> c.popupSeconds = (float) v));
            minY = y;
            TextFieldWidget min = new TextFieldWidget(textRenderer, rx + 62, y, w - 62, 20, Text.literal("Popup min"));
            min.setText(Money.compact(c.popupThreshold));
            min.setChangedListener(s -> { try { c.popupThreshold = Money.parse(s); } catch (Exception ignored) {} });
            addDrawableChild(min);
            y += gap;
            addDrawableChild(ButtonWidget.builder(Text.literal("Test Popup"), b ->
                    HudRenderer.addPopup(client.getSession().getUsername(), Math.max(c.popupThreshold, 250_000_000d)))
                    .dimensions(lx, y, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Money Log (fix rules)..."), b -> client.setScreen(new MoneyLogScreen(this)))
                    .dimensions(rx, y, w, 20).build());
            y += gap + 4;
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx - 75, y, 150, 20).build());
        } else {
            addDrawableChild(ButtonWidget.builder(Text.literal("Giveaways & Games..."), b -> client.setScreen(new GiveawayScreen(this)))
                    .dimensions(cx - 100, y, 200, 20).build());
            y += gap + 70;
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close()).dimensions(cx - 75, y, 150, 20).build());
        }
    }

    private TextFieldWidget field(int x, int y, int w, String value, int max, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 20, Text.empty());
        f.setMaxLength(max);
        f.setText(value);
        f.setChangedListener(onChange);
        return f;
    }

    private void toggle(int x, int y, int w, String label, BooleanSupplier get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label + ": " + (get.getAsBoolean() ? "ON" : "OFF")), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(Text.literal(label + ": " + (get.getAsBoolean() ? "ON" : "OFF")));
        }).dimensions(x, y, w, 20).build());
    }

    private void cycle(int x, int y, int w, String label, Supplier<String> val, Runnable next) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label + ": " + val.get()), b -> {
            next.run();
            b.setMessage(Text.literal(label + ": " + val.get()));
        }).dimensions(x, y, w, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Donut Tracker", width / 2, 7, 0xFFFFD966);
        int lx = width / 2 - 155, rx = width / 2 + 5;
        if (page == 0) {
            if (nameY >= 0) ctx.drawTextWithShadow(textRenderer, "Display name:", lx, nameY + 6, 0xFFFFFFFF);
            if (titleY >= 0) ctx.drawTextWithShadow(textRenderer, "Title text:", lx, titleY + 6, 0xFFFFFFFF);
        } else if (page == 1) {
            if (hexY >= 0) ctx.drawTextWithShadow(textRenderer, "Custom color (#RRGGBB):", lx, hexY + 6, 0xFFFFFFFF);
        } else if (page == 2) {
            if (minY >= 0) ctx.drawTextWithShadow(textRenderer, "Min $:", rx, minY + 6, 0xFFFFFFFF);
        } else {
            ctx.drawCenteredTextWithShadow(textRenderer, "Run giveaways from your YouTube / Twitch / TikTok chat.", width / 2, 78, 0xFFAAAAAA);
            ctx.drawCenteredTextWithShadow(textRenderer, "A giveaway HUD shows viewers what to type while entries are open.", width / 2, 90, 0xFFAAAAAA);
        }
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    private static class Slider extends SliderWidget {
        private final String label;
        private final double min, max;
        private final DoubleConsumer set;

        Slider(int x, int y, int w, String label, double min, double max, double cur, DoubleConsumer set) {
            super(x, y, w, 20, Text.empty(), Math.max(0, Math.min(1, (cur - min) / (max - min))));
            this.label = label;
            this.min = min;
            this.max = max;
            this.set = set;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label + ": " + String.format(Locale.US, "%.2f", min + value * (max - min))));
        }

        @Override
        protected void applyValue() {
            set.accept(min + value * (max - min));
        }
    }
}

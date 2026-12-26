package com.donuttracker.screen;

import com.donuttracker.Config;
import com.donuttracker.chat.StreamChats;
import com.donuttracker.giveaway.Announcer;
import com.donuttracker.giveaway.GameManager;
import com.donuttracker.giveaway.GiveawayManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Consumer;

public class GiveawayScreen extends Screen {
    private final Screen parent;
    private ButtonWidget entriesBtn, chatBtn, gameBtn, announceBtn;
    private int fieldY1, fieldY2;

    public GiveawayScreen(Screen parent) {
        super(Text.literal("Giveaways & Games"));
        this.parent = parent;
    }

    private TextFieldWidget field(int x, int y, int w, String value, int max, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 20, Text.empty());
        f.setMaxLength(max);
        f.setText(value);
        f.setChangedListener(onChange);
        return addDrawableChild(f);
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int lx = width / 2 - 205, rx = width / 2 + 5, fw = 200;
        fieldY1 = 40;
        fieldY2 = 76;
        field(lx, fieldY1, fw, c.giveawayKeyword, 32, s -> c.giveawayKeyword = s.trim());
        field(lx, fieldY2, fw, c.twitchChannel, 40, s -> c.twitchChannel = s.trim());
        field(rx, fieldY1, fw, c.youtubeVideoId, 40, s -> c.youtubeVideoId = s.trim());
        field(rx, fieldY2, fw, c.youtubeApiKey, 80, s -> c.youtubeApiKey = s.trim());

        int y = 106, gap = 24, w = 200;
        entriesBtn = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> { GiveawayManager.open = !GiveawayManager.open; refresh(); })
                .dimensions(lx, y, w, 20).build());
        chatBtn = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            if (StreamChats.connected()) StreamChats.disconnectAll(); else StreamChats.connectAll();
            refresh();
        }).dimensions(rx, y, w, 20).build());
        y += gap;
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear Entrants"), b -> GiveawayManager.clear())
                .dimensions(lx, y, w, 20).build());
        announceBtn = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> { c.announceInChat = !c.announceInChat; refresh(); })
                .dimensions(rx, y, w, 20).build());
        y += gap;
        gameBtn = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> { GameManager.selected = GameManager.selected.next(); refresh(); })
                .dimensions(lx, y, w, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Start Game"), b -> GameManager.start())
                .dimensions(rx, y, w, 20).build());
        y += gap;
        addDrawableChild(ButtonWidget.builder(Text.literal("Stop Game"), b -> GameManager.stop())
                .dimensions(lx, y, w, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Random Draw (no game)"), b -> GiveawayManager.randomDraw())
                .dimensions(rx, y, w, 20).build());
        y += gap;
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
                .dimensions(width / 2 - 75, y, 150, 20).build());
        refresh();
    }

    private void refresh() {
        entriesBtn.setMessage(Text.literal("Entries: " + (GiveawayManager.open ? "OPEN" : "CLOSED")));
        chatBtn.setMessage(Text.literal(StreamChats.connected() ? "Disconnect Stream Chats" : "Connect Stream Chats"));
        gameBtn.setMessage(Text.literal("Game: " + GameManager.selected.label));
        announceBtn.setMessage(Text.literal("Say in MC chat: " + (Config.get().announceInChat ? "ON" : "OFF")));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int lx = width / 2 - 205, rx = width / 2 + 5;
        ctx.drawCenteredTextWithShadow(textRenderer, "Giveaways & Games", width / 2, 12, 0xFFFFD966);
        int g = 0xFFAAAAAA;
        ctx.drawTextWithShadow(textRenderer, "Entry keyword (viewers type: keyword + MC name)", lx, fieldY1 - 10, g);
        ctx.drawTextWithShadow(textRenderer, "Twitch channel", lx, fieldY2 - 10, g);
        ctx.drawTextWithShadow(textRenderer, "YouTube live video ID", rx, fieldY1 - 10, g);
        ctx.drawTextWithShadow(textRenderer, "YouTube API key", rx, fieldY2 - 10, g);

        int y = 106 + 24 * 4 + 28;
        ctx.drawTextWithShadow(textRenderer, "Entrants: " + GiveawayManager.ENTRANTS.size()
                + (GameManager.lastWinner.isEmpty() ? "" : "   Last winner: " + GameManager.lastWinner)
                + (GameManager.running() ? "   [game running]" : ""), lx, y, 0xFFFFFFFF);
        y += 11;
        ctx.drawTextWithShadow(textRenderer, StreamChats.status(), lx, y, g);
        y += 13;
        List<String> log = Announcer.LOG;
        synchronized (log) {
            int from = Math.max(0, log.size() - 7);
            for (int i = from; i < log.size(); i++) {
                String s = log.get(i);
                if (textRenderer.getWidth(s) > 410) s = textRenderer.trimToWidth(s, 400) + "...";
                ctx.drawTextWithShadow(textRenderer, s, lx, y, 0xFFDDDDDD);
                y += 10;
            }
        }
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }
}

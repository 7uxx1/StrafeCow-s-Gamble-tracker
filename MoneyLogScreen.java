package com.donuttracker.screen;

import com.donuttracker.PaymentTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Shows chat lines that contain '$' but matched no rule, so the rules can be tuned. */
public class MoneyLogScreen extends Screen {
    private final Screen parent;

    public MoneyLogScreen(Screen parent) {
        super(Text.literal("Money Log"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Copy all"), b -> {
            synchronized (PaymentTracker.UNMATCHED) {
                client.keyboard.setClipboard(String.join("\n", PaymentTracker.UNMATCHED));
            }
        }).dimensions(cx - 155, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), b -> PaymentTracker.UNMATCHED.clear())
                .dimensions(cx - 50, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close()).dimensions(cx + 55, y, 100, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "Money Log", width / 2, 8, 0xFFFFD966);
        ctx.drawCenteredTextWithShadow(textRenderer, "Chat lines with a $ that matched no rule. Do an auction/order action,", width / 2, 22, 0xFFAAAAAA);
        ctx.drawCenteredTextWithShadow(textRenderer, "come back here, press Copy all and send them to get the rules fixed.", width / 2, 33, 0xFFAAAAAA);
        int y = 50, maxLines = Math.max(1, (height - 90) / 10);
        List<String> l = PaymentTracker.UNMATCHED;
        synchronized (l) {
            int from = Math.max(0, l.size() - maxLines);
            for (int i = from; i < l.size(); i++) {
                String s = l.get(i);
                if (textRenderer.getWidth(s) > width - 24) s = textRenderer.trimToWidth(s, width - 36) + "...";
                ctx.drawTextWithShadow(textRenderer, s, 12, y, 0xFFDDDDDD);
                y += 10;
            }
            if (l.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, "(nothing yet)", width / 2, y, 0xFF777777);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}

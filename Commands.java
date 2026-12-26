package com.donuttracker;

import com.donuttracker.giveaway.GameManager;
import com.donuttracker.screen.MoneyLogScreen;
import com.donuttracker.screen.SettingsScreen;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.text.Text;

public final class Commands {
    private Commands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> d, CommandRegistryAccess access) {
        d.register(ClientCommandManager.literal("dt")
                .then(ClientCommandManager.literal("gui").executes(ctx -> {
                    DonutTrackerClient.pending = () -> MinecraftClient.getInstance().setScreen(new SettingsScreen(null));
                    return 1;
                }))
                .then(ClientCommandManager.literal("test")
                        .executes(ctx -> test(ctx.getSource(), "300m"))
                        .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                .executes(ctx -> test(ctx.getSource(), StringArgumentType.getString(ctx, "amount")))))
                .then(ClientCommandManager.literal("found")
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    String n = StringArgumentType.getString(ctx, "name");
                                    boolean ok = GameManager.markFound(n);
                                    ctx.getSource().sendFeedback(Text.literal(ok ? "Marked " + n + " as found." : "No such hider (or no game running)."));
                                    return ok ? 1 : 0;
                                })))
                .then(ClientCommandManager.literal("debug").executes(ctx -> {
                    Config c = Config.get();
                    c.debugChat = !c.debugChat;
                    Config.save();
                    ctx.getSource().sendFeedback(Text.literal("Chat debug " + (c.debugChat ? "ON (see giveaway log / latest.log)" : "OFF")));
                    return 1;
                }))
                .then(ClientCommandManager.literal("log").executes(ctx -> {
                    DonutTrackerClient.pending = () -> MinecraftClient.getInstance().setScreen(new MoneyLogScreen(null));
                    return 1;
                }))
                .then(ClientCommandManager.literal("resetrules").executes(ctx -> {
                    Config c = Config.get();
                    c.rules = Config.defaultRules();
                    Config.save();
                    PaymentTracker.compile();
                    ctx.getSource().sendFeedback(Text.literal("Chat rules reset to defaults."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("sim")
                        .then(ClientCommandManager.argument("category", StringArgumentType.word())
                                .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                        .executes(ctx -> {
                                            try {
                                                Category cat = Category.valueOf(StringArgumentType.getString(ctx, "category").toUpperCase());
                                                double amt = Money.parse(StringArgumentType.getString(ctx, "amount"));
                                                PaymentTracker.record(cat, "TestUser", amt, true);
                                                return 1;
                                            } catch (Exception e) {
                                                ctx.getSource().sendFeedback(Text.literal("Try: /dt sim pay_in 5m  (categories: PAY_IN PAY_OUT AH_SELL AH_BUY ORDER_FILL ORDER_PLACE ORDER_REFUND)"));
                                                return 0;
                                            }
                                        }))))
                .then(ClientCommandManager.literal("reload").executes(ctx -> {
                    Config.load();
                    PaymentTracker.compile();
                    ctx.getSource().sendFeedback(Text.literal("Config reloaded."));
                    return 1;
                })));
    }

    private static int test(FabricClientCommandSource src, String amountStr) {
        try {
            double amt = Money.parse(amountStr);
            HudRenderer.addPopup(MinecraftClient.getInstance().getSession().getUsername(), amt);
            return 1;
        } catch (Exception e) {
            src.sendFeedback(Text.literal("Bad amount. Try /dt test 300m"));
            return 0;
        }
    }
}

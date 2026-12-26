package com.donuttracker.giveaway;

import com.donuttracker.Config;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Logs messages to the GUI and (optionally) sends them to Minecraft chat, rate-limited. */
public final class Announcer {
    private Announcer() {}

    public static final List<String> LOG = Collections.synchronizedList(new ArrayList<>());
    private static final ArrayDeque<String> OUT = new ArrayDeque<>();
    private static long lastSent;

    public static void log(String s) {
        LOG.add(s);
        while (LOG.size() > 60) LOG.remove(0);
    }

    public static void say(String msg) {
        log(msg);
        if (Config.get().announceInChat) {
            synchronized (OUT) { OUT.add(msg); }
        }
    }

    public static void clearQueue() {
        synchronized (OUT) { OUT.clear(); }
    }

    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        long now = System.currentTimeMillis();
        if (now - lastSent < Config.get().chatCooldownMs) return;
        String m;
        synchronized (OUT) { m = OUT.poll(); }
        if (m == null) return;
        lastSent = now;
        String full = Config.get().chatPrefix + m;
        // Never let an announcement be interpreted as a command.
        while (full.startsWith("/")) full = full.substring(1);
        if (full.length() > 250) full = full.substring(0, 250);
        mc.getNetworkHandler().sendChatMessage(full);
    }
}

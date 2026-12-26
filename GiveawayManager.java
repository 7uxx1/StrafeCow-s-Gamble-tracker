package com.donuttracker.giveaway;

import com.donuttracker.Config;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

public final class GiveawayManager {
    private GiveawayManager() {}

    public record Entrant(String platform, String viewer, String mc) {}

    public static final List<Entrant> ENTRANTS = new CopyOnWriteArrayList<>();
    public static volatile boolean open = false;
    private static final Pattern MC_NAME = Pattern.compile("^\\.?[A-Za-z0-9_]{3,16}$");
    private static final Random R = new Random();

    /** Called from stream chat threads. Expects: "<keyword> <minecraftUsername>". */
    public static synchronized void onStreamChat(String platform, String viewer, String message) {
        if (!open || message == null) return;
        String kw = Config.get().giveawayKeyword;
        String m = message.trim();
        if (kw.isEmpty() || !m.regionMatches(true, 0, kw, 0, kw.length())) return;
        if (m.length() > kw.length() && !Character.isWhitespace(m.charAt(kw.length()))) return;
        String[] parts = m.substring(kw.length()).trim().split("\\s+");
        if (parts.length == 0 || !MC_NAME.matcher(parts[0]).matches()) return;
        String mc = parts[0];

        for (Entrant e : ENTRANTS) {
            if (e.mc().equalsIgnoreCase(mc) && !(e.platform().equals(platform) && e.viewer().equalsIgnoreCase(viewer))) {
                return; // username already claimed by someone else
            }
        }
        ENTRANTS.removeIf(e -> e.platform().equals(platform) && e.viewer().equalsIgnoreCase(viewer)); // allow fixing a typo
        ENTRANTS.add(new Entrant(platform, viewer, mc));
        Announcer.log("+ " + mc + " (" + platform + ": " + viewer + ")");
    }

    public static void clear() { ENTRANTS.clear(); }

    public static void randomDraw() {
        if (ENTRANTS.isEmpty()) { Announcer.log("No entrants."); return; }
        Entrant e = ENTRANTS.get(R.nextInt(ENTRANTS.size()));
        GameManager.lastWinner = e.mc();
        Announcer.say("Random draw winner: " + e.mc() + "!");
    }
}

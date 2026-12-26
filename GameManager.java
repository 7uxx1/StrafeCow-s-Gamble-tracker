package com.donuttracker.giveaway;

import com.donuttracker.Config;

import java.util.*;

/**
 * Runs minigames among giveaway entrants. Everything is announced via {@link Announcer}.
 * The mod never pays anyone automatically - you pay the winner yourself.
 */
public final class GameManager {
    private GameManager() {}

    public enum Type {
        HIGHEST_CARD("Highest Card Wins"), DOORS("50/50 Doors"), BOMB("Pass the Bomb"), HIDE_SEEK("Hide & Seek");
        public final String label;
        Type(String l) { label = l; }
        public Type next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public static Type selected = Type.HIGHEST_CARD;
    public static volatile String lastWinner = "";

    private static final Random R = new Random();
    private record Step(long at, String msg, Runnable run) {}
    private static final List<Step> SCRIPT = new ArrayList<>();
    private static long cursor;
    private static HideSeek hs;

    public static boolean running() { return !SCRIPT.isEmpty() || hs != null; }

    public static void stop() {
        SCRIPT.clear();
        hs = null;
        Announcer.clearQueue();
    }

    public static void tick() {
        long now = System.currentTimeMillis();
        while (!SCRIPT.isEmpty() && SCRIPT.get(0).at() <= now) {
            Step s = SCRIPT.remove(0);
            if (s.msg() != null) Announcer.say(s.msg());
            if (s.run() != null) s.run().run();
        }
        if (hs != null) hs.tick(now);
    }

    public static boolean markFound(String name) { return hs != null && hs.found(name); }

    private static void add(long delayMs, String msg) {
        cursor += delayMs;
        SCRIPT.add(new Step(cursor, msg, null));
    }

    private static void win(long delayMs, String msg, String winner) {
        cursor += delayMs;
        SCRIPT.add(new Step(cursor, msg, () -> lastWinner = winner));
    }

    public static void start() {
        stop();
        lastWinner = "";
        List<String> pool = new ArrayList<>();
        for (GiveawayManager.Entrant e : GiveawayManager.ENTRANTS) pool.add(e.mc());
        if (pool.size() < 2) { Announcer.log("Need at least 2 entrants."); return; }
        Collections.shuffle(pool, R);
        int total = pool.size();
        int max = Math.max(2, Config.get().maxGamePlayers);
        if (pool.size() > max) pool = new ArrayList<>(pool.subList(0, max));

        cursor = System.currentTimeMillis();
        add(0, selected.label + "! " + (total > pool.size() ? pool.size() + " players drawn from " + total + ": " : pool.size() + " players: ")
                + String.join(", ", pool));

        switch (selected) {
            case HIGHEST_CARD -> highestCard(pool);
            case DOORS -> doors(pool);
            case BOMB -> bomb(pool);
            case HIDE_SEEK -> {
                SCRIPT.clear();
                hs = new HideSeek(pool);
            }
        }
    }

    // ---------------------------------------------------------------- Highest card
    private static final String[] RANKS = {"2", "3", "4", "5", "6", "7", "8", "9", "10", "Jack", "Queen", "King", "Ace"};
    private static final String[] SUITS = {"Spades", "Hearts", "Diamonds", "Clubs"};

    private static void highestCard(List<String> pool) {
        List<String> contenders = new ArrayList<>(pool);
        int round = 1;
        while (true) {
            if (round > 1) add(2500, "Tie! " + String.join(", ", contenders) + " draw again.");
            Map<String, Integer> ranks = new LinkedHashMap<>();
            for (String p : contenders) {
                int rank = R.nextInt(13);
                String suit = SUITS[R.nextInt(4)];
                ranks.put(p, rank);
                add(1700, p + " draws the " + RANKS[rank] + " of " + suit);
            }
            int best = Collections.max(ranks.values());
            List<String> top = new ArrayList<>();
            for (var e : ranks.entrySet()) if (e.getValue() == best) top.add(e.getKey());
            if (top.size() == 1) {
                win(2000, "WINNER: " + top.get(0) + " with the " + RANKS[best] + "!", top.get(0));
                return;
            }
            contenders = top;
            round++;
        }
    }

    // ---------------------------------------------------------------- 50/50 doors
    private static void doors(List<String> pool) {
        List<String> alive = new ArrayList<>(pool);
        int round = 1;
        while (alive.size() > 1) {
            add(3000, "Round " + round + ": " + alive.size() + " players left. Pick door 1 or door 2!");
            List<String> out = new ArrayList<>();
            for (String p : alive) {
                int pick = 1 + R.nextInt(2), safe = 1 + R.nextInt(2);
                boolean ok = pick == safe;
                add(1500, p + " opens door " + pick + "... " + (ok ? "SAFE!" : "ELIMINATED!"));
                if (!ok) out.add(p);
            }
            if (out.size() == alive.size()) {
                add(1500, "Everyone fell! Round replayed.");
                continue;
            }
            alive.removeAll(out);
            round++;
        }
        win(2000, "WINNER: " + alive.get(0) + "!", alive.get(0));
    }

    // ---------------------------------------------------------------- Pass the bomb
    private static void bomb(List<String> pool) {
        List<String> alive = new ArrayList<>(pool);
        int round = 1;
        while (alive.size() > 1) {
            String holder = alive.get(R.nextInt(alive.size()));
            add(2500, "Round " + round + ": the bomb starts with " + holder + "!");
            int passes = 3 + R.nextInt(4);
            for (int i = 0; i < passes; i++) {
                String next;
                do { next = alive.get(R.nextInt(alive.size())); } while (next.equals(holder));
                add(1800, holder + " passes the bomb to " + next + "!");
                holder = next;
            }
            add(2000, "BOOM! " + holder + " is out!");
            alive.remove(holder);
            round++;
        }
        win(2000, "WINNER: " + alive.get(0) + "!", alive.get(0));
    }

    // ---------------------------------------------------------------- Hide & seek
    private static final class HideSeek {
        final String seeker;
        final List<String> hiders = new ArrayList<>();
        final Set<String> found = new HashSet<>();
        long hideEnd, seekEnd;
        int phase = 0; // 0 hide, 1 seek, 2 done
        boolean s30, s10, k60, k30, k10;

        HideSeek(List<String> pool) {
            seeker = pool.get(0);
            hiders.addAll(pool.subList(1, pool.size()));
            Config c = Config.get();
            hideEnd = System.currentTimeMillis() + c.hideSeconds * 1000L;
            Announcer.say("Seeker: " + seeker + "! Hiders: " + String.join(", ", hiders)
                    + ". You have " + c.hideSeconds + "s to hide!");
        }

        boolean found(String name) {
            if (phase != 1) return false;
            for (String h : hiders) {
                if (h.equalsIgnoreCase(name) && found.add(h)) {
                    Announcer.say(seeker + " found " + h + "! (" + (hiders.size() - found.size()) + " left)");
                    return true;
                }
            }
            return false;
        }

        void tick(long now) {
            Config c = Config.get();
            if (phase == 0) {
                long left = hideEnd - now;
                if (left <= 30000 && !s30 && c.hideSeconds > 40) { s30 = true; Announcer.say("30 seconds left to hide!"); }
                if (left <= 10000 && !s10 && c.hideSeconds > 15) { s10 = true; Announcer.say("10 seconds left to hide!"); }
                if (left <= 0) {
                    phase = 1;
                    seekEnd = now + c.seekSeconds * 1000L;
                    Announcer.say("Ready or not! " + seeker + " go find them! " + c.seekSeconds + "s on the clock.");
                }
            } else if (phase == 1) {
                if (found.size() == hiders.size()) {
                    phase = 2;
                    finish(seeker, "WINNER: " + seeker + " found everyone!");
                    return;
                }
                long left = seekEnd - now;
                if (left <= 60000 && !k60 && c.seekSeconds > 90) { k60 = true; Announcer.say("60 seconds left!"); }
                if (left <= 30000 && !k30 && c.seekSeconds > 45) { k30 = true; Announcer.say("30 seconds left!"); }
                if (left <= 10000 && !k10) { k10 = true; Announcer.say("10 seconds left!"); }
                if (left <= 0) {
                    phase = 2;
                    List<String> alive = new ArrayList<>(hiders);
                    alive.removeAll(found);
                    String names = String.join(", ", alive);
                    finish(names, "Time's up! Hiders who survived: " + names);
                }
            }
        }

        private void finish(String winner, String msg) {
            lastWinner = winner;
            Announcer.say(msg);
            GameManager.hs = null;
        }
    }
}

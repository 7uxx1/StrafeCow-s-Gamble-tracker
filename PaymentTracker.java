package com.donuttracker;

import com.donuttracker.giveaway.Announcer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads money chat lines, classifies them with the configured rules, and keeps session / day / lifetime totals. */
public final class PaymentTracker {
    private PaymentTracker() {}

    private static final int N = Category.values().length;
    private static final double[] SESS_AMT = new double[N];
    private static final int[] SESS_CNT = new int[N];

    public static long sessionStart = System.currentTimeMillis();
    public static String lastDesc;
    public static double lastDelta;

    /** Chat lines containing '$' that matched no rule - shown in the Money Log screen for tuning. */
    public static final List<String> UNMATCHED = Collections.synchronizedList(new ArrayList<>());

    private record Compiled(Category cat, Pattern p) {}
    private static final List<Compiled> RULES = new ArrayList<>();
    private static String lastRaw = "";
    private static long lastRawAt;

    public static void compile() {
        RULES.clear();
        for (Config.Rule r : Config.get().rules) {
            if (!r.enabled) continue;
            try {
                RULES.add(new Compiled(Category.valueOf(r.category.trim().toUpperCase()),
                        Pattern.compile(r.regex, Pattern.CASE_INSENSITIVE)));
            } catch (Exception e) {
                DonutTrackerClient.LOGGER.warn("Skipping bad rule [{} / {}]: {}", r.category, r.regex, e.getMessage());
            }
        }
    }

    public static void resetSession() {
        Arrays.fill(SESS_AMT, 0);
        Arrays.fill(SESS_CNT, 0);
        sessionStart = System.currentTimeMillis();
        lastDesc = null;
        lastDelta = 0;
    }

    public static void resetToday() {
        Config c = Config.get();
        Arrays.fill(c.dayAmt, 0);
        Arrays.fill(c.dayCnt, 0);
        c.dayKey = LocalDate.now().toString();
        Config.save();
    }

    private static void rollDay() {
        Config c = Config.get();
        String today = LocalDate.now().toString();
        if (!today.equals(c.dayKey)) {
            c.dayKey = today;
            Arrays.fill(c.dayAmt, 0);
            Arrays.fill(c.dayCnt, 0);
        }
    }

    /** mode: 0 session, 1 today, 2 lifetime. Values are signed (costs are negative). */
    public static double[] amt(int mode) {
        rollDay();
        Config c = Config.get();
        return mode == 0 ? SESS_AMT : mode == 1 ? c.dayAmt : c.lifetimeAmt;
    }

    public static int[] cnt(int mode) {
        rollDay();
        Config c = Config.get();
        return mode == 0 ? SESS_CNT : mode == 1 ? c.dayCnt : c.lifetimeCnt;
    }

    public static double net(int mode) {
        double s = 0;
        for (double v : amt(mode)) s += v;
        return s;
    }

    private static boolean tracked(Category cat) {
        Config c = Config.get();
        return switch (cat.group) {
            case "Payments" -> c.trackPay;
            case "Auction" -> c.trackAuction;
            default -> c.trackOrders;
        };
    }

    private static String group(Matcher m, String name) {
        try { return m.group(name); } catch (IllegalArgumentException e) { return null; }
    }

    public static void handle(String raw) {
        long now = System.currentTimeMillis();
        if (raw.equals(lastRaw) && now - lastRawAt < 150) return;
        lastRaw = raw;
        lastRawAt = now;

        Config c = Config.get();
        if (c.debugChat && raw.indexOf('$') >= 0) {
            DonutTrackerClient.LOGGER.info("[debug] {}", raw);
            Announcer.log("[debug] " + raw);
        }

        for (Compiled r : RULES) {
            Matcher m = r.p().matcher(raw);
            if (!m.find()) continue;
            if (!tracked(r.cat())) return;
            double amount;
            try { amount = Money.parse(group(m, "amount")); } catch (Exception e) { return; }
            if (amount <= 0) return;
            record(r.cat(), group(m, "name"), amount, false);
            return;
        }

        if (raw.indexOf('$') >= 0 && !raw.contains("\u00bb") && !raw.startsWith("<")) {
            UNMATCHED.add(raw.length() > 220 ? raw.substring(0, 220) : raw);
            while (UNMATCHED.size() > 40) UNMATCHED.remove(0);
        }
    }

    /** simulated = only affects this session (used by /dt sim so tests don't pollute saved totals). */
    public static void record(Category cat, String who, double amount, boolean simulated) {
        Config c = Config.get();
        rollDay();
        int i = cat.ordinal();
        double signed = cat.income ? amount : -amount;
        SESS_AMT[i] += signed;
        SESS_CNT[i]++;
        if (!simulated) {
            c.dayAmt[i] += signed;
            c.dayCnt[i]++;
            c.lifetimeAmt[i] += signed;
            c.lifetimeCnt[i]++;
        }
        lastDelta = signed;
        lastDesc = cat.label + (who != null ? " " + who : "");
        HudRenderer.addChange(signed);
        if (!simulated) Config.save();
        if (cat == Category.PAY_IN && who != null && c.popupEnabled && amount >= c.popupThreshold) {
            HudRenderer.addPopup(who, amount);
        }
    }
}

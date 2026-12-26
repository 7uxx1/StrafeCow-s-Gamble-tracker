package com.donuttracker.chat;

import com.donuttracker.Config;

public final class StreamChats {
    private StreamChats() {}

    private static TwitchChat twitch;
    private static YouTubeChat youtube;
    private static LocalBridge bridge;

    public static void startBridge() {
        Config c = Config.get();
        if (c.bridgeEnabled && bridge == null) {
            bridge = new LocalBridge();
            bridge.start(c.bridgePort);
        }
    }

    public static void connectAll() {
        disconnectAll();
        Config c = Config.get();
        if (!c.twitchChannel.isBlank()) { twitch = new TwitchChat(c.twitchChannel); twitch.start(); }
        if (!c.youtubeVideoId.isBlank() && !c.youtubeApiKey.isBlank()) { youtube = new YouTubeChat(c.youtubeVideoId, c.youtubeApiKey); youtube.start(); }
    }

    public static void disconnectAll() {
        if (twitch != null) { twitch.stop(); twitch = null; }
        if (youtube != null) { youtube.stop(); youtube = null; }
    }

    public static boolean connected() { return twitch != null || youtube != null; }

    public static String status() {
        String t = twitch == null ? "off" : twitch.status;
        String y = youtube == null ? "off" : youtube.status;
        String b = Config.get().bridgeEnabled ? "port " + Config.get().bridgePort : "off";
        return "Twitch: " + t + "  |  YouTube: " + y + "  |  TikTok bridge: " + b;
    }
}

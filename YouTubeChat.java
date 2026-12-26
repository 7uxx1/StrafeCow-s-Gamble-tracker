package com.donuttracker.chat;

import com.donuttracker.giveaway.GiveawayManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * Polls the YouTube Data API v3 live chat. Needs an API key + the live video ID.
 * Note: each poll costs quota (5 units; default quota is 10,000/day), so only connect while the giveaway is running.
 */
public class YouTubeChat implements Runnable {
    private final String videoId, apiKey;
    private volatile boolean running;
    private Thread thread;
    private final HttpClient http = HttpClient.newHttpClient();
    public volatile String status = "Disconnected";

    public YouTubeChat(String videoId, String apiKey) {
        this.videoId = videoId.trim();
        this.apiKey = apiKey.trim();
    }

    public void start() {
        running = true;
        thread = new Thread(this, "DT-YouTube");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) thread.interrupt();
        status = "Disconnected";
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private JsonObject get(String url) throws IOException, InterruptedException {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) {
            String b = r.body();
            throw new IOException("HTTP " + r.statusCode() + " " + (b.length() > 120 ? b.substring(0, 120) : b));
        }
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    @Override
    public void run() {
        try {
            status = "Looking up stream...";
            JsonObject v = get("https://www.googleapis.com/youtube/v3/videos?part=liveStreamingDetails&id=" + enc(videoId) + "&key=" + enc(apiKey));
            JsonArray items = v.getAsJsonArray("items");
            if (items == null || items.size() == 0) { status = "Video not found (check ID / key)"; return; }
            JsonObject det = items.get(0).getAsJsonObject().getAsJsonObject("liveStreamingDetails");
            if (det == null || !det.has("activeLiveChatId")) { status = "No active live chat on that video"; return; }
            String chatId = det.get("activeLiveChatId").getAsString();
            String token = null;
            boolean first = true;
            status = "Connected";
            while (running) {
                String url = "https://www.googleapis.com/youtube/v3/liveChat/messages?part=snippet,authorDetails&liveChatId="
                        + enc(chatId) + "&key=" + enc(apiKey) + (token != null ? "&pageToken=" + enc(token) : "");
                JsonObject r = get(url);
                long wait = Math.max(8000, r.has("pollingIntervalMillis") ? r.get("pollingIntervalMillis").getAsLong() : 5000);
                if (!first && r.has("items")) {
                    for (JsonElement el : r.getAsJsonArray("items")) {
                        JsonObject it = el.getAsJsonObject();
                        JsonObject sn = it.getAsJsonObject("snippet");
                        if (sn == null || !sn.has("displayMessage")) continue;
                        String author = it.getAsJsonObject("authorDetails").get("displayName").getAsString();
                        GiveawayManager.onStreamChat("youtube", author, sn.get("displayMessage").getAsString());
                    }
                }
                first = false; // skip chat history from before we connected
                if (r.has("nextPageToken")) token = r.get("nextPageToken").getAsString();
                Thread.sleep(wait);
            }
        } catch (InterruptedException ignored) {
        } catch (Exception e) {
            status = "Error: " + e.getMessage();
        }
    }
}

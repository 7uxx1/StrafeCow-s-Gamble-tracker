package com.donuttracker.chat;

import com.donuttracker.DonutTrackerClient;
import com.donuttracker.giveaway.GiveawayManager;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Tiny loopback-only HTTP endpoint so external tools (the TikTok bridge script) can push chat in:
 * POST http://127.0.0.1:PORT/chat  {"platform":"tiktok","user":"name","message":"!7uxx Steve"}
 */
public class LocalBridge {
    private HttpServer server;

    public void start(int port) {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
            server.createContext("/chat", ex -> {
                try {
                    if (!"POST".equals(ex.getRequestMethod())) { ex.sendResponseHeaders(405, -1); return; }
                    String body = new String(ex.getRequestBody().readNBytes(8192), StandardCharsets.UTF_8);
                    JsonObject o = JsonParser.parseString(body).getAsJsonObject();
                    GiveawayManager.onStreamChat(o.get("platform").getAsString(), o.get("user").getAsString(), o.get("message").getAsString());
                    ex.sendResponseHeaders(204, -1);
                } catch (Exception e) {
                    try { ex.sendResponseHeaders(400, -1); } catch (IOException ignored) {}
                } finally {
                    ex.close();
                }
            });
            server.setExecutor(null);
            server.start();
            DonutTrackerClient.LOGGER.info("Chat bridge listening on 127.0.0.1:{}", port);
        } catch (IOException e) {
            DonutTrackerClient.LOGGER.warn("Could not start chat bridge on port {}: {}", port, e.getMessage());
        }
    }

    public void stop() {
        if (server != null) server.stop(0);
    }
}

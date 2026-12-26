package com.donuttracker.chat;

import com.donuttracker.giveaway.GiveawayManager;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/** Anonymous read-only Twitch IRC connection (no login needed). */
public class TwitchChat implements Runnable {
    private final String channel;
    private volatile boolean running;
    private Socket socket;
    public volatile String status = "Disconnected";

    public TwitchChat(String channel) {
        this.channel = channel.toLowerCase().replace("#", "").trim();
    }

    public void start() {
        running = true;
        Thread t = new Thread(this, "DT-Twitch");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        status = "Disconnected";
    }

    private static void send(BufferedWriter out, String line) throws IOException {
        out.write(line + "\r\n");
        out.flush();
    }

    @Override
    public void run() {
        while (running) {
            try {
                status = "Connecting...";
                socket = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                send(out, "PASS SCHMOOPIIE");
                send(out, "NICK justinfan" + (10000 + new Random().nextInt(89999)));
                send(out, "JOIN #" + channel);
                status = "Connected to #" + channel;
                String line;
                while (running && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) { send(out, "PONG" + line.substring(4)); continue; }
                    int i = line.indexOf(" PRIVMSG ");
                    if (i > 0 && line.startsWith(":") && line.indexOf('!') > 0) {
                        String user = line.substring(1, line.indexOf('!'));
                        int m = line.indexOf(" :", i);
                        if (m > 0) GiveawayManager.onStreamChat("twitch", user, line.substring(m + 2));
                    }
                }
            } catch (Exception e) {
                if (running) status = "Error: " + e.getMessage();
            }
            if (running) {
                status = "Reconnecting...";
                try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
            }
        }
    }
}

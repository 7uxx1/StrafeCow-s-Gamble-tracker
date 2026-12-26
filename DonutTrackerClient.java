package com.donuttracker;

import com.donuttracker.chat.StreamChats;
import com.donuttracker.giveaway.Announcer;
import com.donuttracker.giveaway.GameManager;
import com.donuttracker.screen.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DonutTrackerClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("donuttracker");
    public static KeyBinding openKey;
    /** Run on the next client tick (used by commands so the chat screen closes first). */
    public static volatile Runnable pending;

    @Override
    public void onInitializeClient() {
        Config.load();
        PaymentTracker.compile();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("donuttracker", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.donuttracker.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) PaymentTracker.handle(message.getString());
        });

        HudElementRegistry.addLast(Identifier.of("donuttracker", "hud"), HudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new SettingsScreen(null));
            }
            Runnable r = pending;
            if (r != null) { pending = null; r.run(); }
            GameManager.tick();
            Announcer.tick();
        });

        ClientCommandRegistrationCallback.EVENT.register(Commands::register);
        StreamChats.startBridge();
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> { StreamChats.disconnectAll(); Config.save(); });
    }
}

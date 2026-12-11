package dev.kavodll.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;

public final class KavoClient implements ClientModInitializer {
    private static final Path ACTION = Path.of(System.getProperty("user.home"), ".kavodll", "action.txt");

    private static boolean localWorld(MinecraftClient client) {
        return client.player != null && client.world != null
                && client.getServer() != null && !client.getServer().isRemote();
    }

    @Override public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.kavodll.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G,
            KeyBinding.Category.create(Identifier.of("kavodll", "tools"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (localWorld(client) && client.currentScreen == null) {
                    client.setScreen(new LocalMenu());
                }
            }
        });
    }

    private static final class LocalMenu extends Screen {
        private String status = "Local world only";
        LocalMenu() { super(Text.literal("KavoDLL")); }

        @Override protected void init() {
            int w = Math.min(210, width - 24);
            int x = (width - w) / 2;
            int y = height / 2 - 48;
            addDrawableChild(ButtonWidget.builder(Text.literal("Show coordinates"),
                b -> runAction("COORDS")).dimensions(x, y, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Set day (requires commands)"),
                b -> runAction("DAY")).dimensions(x, y + 24, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Read local action file"),
                b -> readAction()).dimensions(x, y + 48, w, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Close"),
                b -> close()).dimensions(x, y + 72, w, 20).build());
        }

        private void readAction() {
            if (client == null || !localWorld(client)) { status = "Unavailable outside local world"; return; }
            try (var stream = Files.newInputStream(ACTION)) {
                byte[] bytes = stream.readNBytes(65);
                if (bytes.length > 64) { status = "Action file too long"; return; }
                runAction(new String(bytes, StandardCharsets.UTF_8).strip().toUpperCase(Locale.ROOT));
            } catch (Exception ex) { status = "No readable action.txt"; }
        }

        private void runAction(String action) {
            if (client == null || !localWorld(client)) { status = "Unavailable outside local world"; return; }
            var player = client.player;
            switch (action) {
                case "COORDS" -> {
                    var pos = player.getBlockPos();
                    status = "XYZ: " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ();
                }
                case "DAY", "CLEAR_WEATHER" -> {
                    var network = client.getNetworkHandler();
                    if (network == null) { status = "Not connected"; return; }
                    network.sendChatCommand(action.equals("DAY") ? "time set day" : "weather clear");
                    status = "Command sent; normal game permissions apply";
                }
                default -> status = "Unknown action: use COORDS, DAY or CLEAR_WEATHER";
            }
        }

        @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 75, 0xFFD4A0FF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, height / 2 + 54, 0xFFFFFFFF);
        }
        @Override public boolean shouldPause() { return false; }
    }
}

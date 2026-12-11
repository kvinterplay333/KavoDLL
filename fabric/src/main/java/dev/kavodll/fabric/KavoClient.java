package dev.kavodll.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.Locale;

public final class KavoClient implements ClientModInitializer {
    private boolean openRequested;

    private static boolean localWorld(MinecraftClient client) {
        return client.player != null && client.world != null
                && client.getServer() != null && !client.getServer().isRemote();
    }

    @Override public void onInitializeClient() {
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.strip().equalsIgnoreCase("&Inject")) return true;
            MinecraftClient client = MinecraftClient.getInstance();
            if (localWorld(client)) openRequested = true;
            else if (client.player != null) {
                client.player.sendMessage(Text.literal("OptimizerGOVNO: private singleplayer only."), false);
            }
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!openRequested) return;
            openRequested = false;
            if (localWorld(client)) client.setScreen(new LocalMenu());
        });
    }

    private static final class LocalMenu extends Screen {
        private String status = "Ready. Enter a local action.";
        private String draft = "COORDS";
        private TextFieldWidget editor;
        LocalMenu() { super(Text.literal("OptimizerGOVNO")); }

        @Override protected void init() {
            int w = Math.min(350, width - 24);
            int x = (width - w) / 2;
            int y = height / 2 - 42;
            editor = new TextFieldWidget(textRenderer, x, y, w, 20, Text.literal("Local action"));
            editor.setMaxLength(64);
            editor.setText(draft);
            editor.setChangedListener(value -> draft = value);
            addDrawableChild(editor);
            int half = (w - 4) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("Execute"),
                b -> runAction(editor.getText())).dimensions(x, y + 26, half, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Clear"),
                b -> { editor.setText(""); status = "Cleared."; })
                .dimensions(x + half + 4, y + 26, w - half - 4, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Close"),
                b -> close()).dimensions(x, y + 52, w, 20).build());
        }

        private void runAction(String input) {
            if (client == null || !localWorld(client)) {
                status = "Unavailable outside private singleplayer";
                return;
            }
            String action = input.strip().toUpperCase(Locale.ROOT);
            var player = client.player;
            switch (action) {
                case "COORDS" -> {
                    var pos = player.getBlockPos();
                    status = "XYZ: " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ();
                }
                case "DAY", "NIGHT", "CLEAR_WEATHER" -> {
                    var network = client.getNetworkHandler();
                    if (network == null) { status = "Not connected"; return; }
                    String command = switch (action) {
                        case "DAY" -> "time set day";
                        case "NIGHT" -> "time set night";
                        default -> "weather clear";
                    };
                    network.sendChatCommand(command);
                    status = "Command sent; game permissions apply.";
                }
                default -> status = "Unknown action.";
            }
        }

        @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 82, 0xFFD4A0FF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Local action editor"), width / 2, height / 2 - 67, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("COORDS | DAY | NIGHT | CLEAR_WEATHER"), width / 2, height / 2 - 54, 0xFFBBBBBB);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, height / 2 + 41, 0xFFFFFFFF);
        }
        @Override public boolean shouldPause() { return false; }
    }
}

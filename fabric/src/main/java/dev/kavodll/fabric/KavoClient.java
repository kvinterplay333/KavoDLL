package dev.kavodll.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.registry.Registries;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.*;

public final class KavoClient implements ClientModInitializer {
    private static final int LIMIT = 8192;
    private static final Path SCRIPTS = FabricLoader.getInstance().getConfigDir()
            .resolve("OptimizerGOVNO").resolve("scripts");
    private static final Set<String> ACTIONS = Set.of("COORDS", "TARGET", "DAY", "NIGHT", "CLEAR_WEATHER");
    private String pending;

    private static boolean localWorld(MinecraftClient client) {
        return client.player != null && client.world != null
                && client.getServer() != null && !client.getServer().isRemote();
    }

    @Override public void onInitializeClient() {
        try { Files.createDirectories(SCRIPTS); }
        catch (IOException ex) { System.err.println("[OptimizerGOVNO] " + ex.getMessage()); }
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String[] parts = message.strip().split("\\s+", 2);
            if (!parts[0].equalsIgnoreCase("&Inject")) return true;
            MinecraftClient client = MinecraftClient.getInstance();
            if (localWorld(client)) pending = parts.length == 1 ? "" : parts[1];
            else if (client.player != null)
                client.player.sendMessage(Text.literal("OptimizerGOVNO: private singleplayer only."), false);
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pending == null) return;
            String name = pending;
            pending = null;
            if (!localWorld(client)) return;
            if (name.isEmpty()) {
                client.setScreen(new LocalMenu("COORDS\nTARGET", "Ready."));
                return;
            }
            try {
                client.setScreen(new LocalMenu(load(name), "Loaded " + name + ". Review and Execute."));
            } catch (IOException ex) {
                client.setScreen(new LocalMenu("", ex.getMessage()));
            }
        });
    }

    private static String load(String name) throws IOException {
        if (!name.matches("[a-zA-Z0-9_-]{1,60}\\.txt"))
            throw new IOException("Use a simple filename, e.g. demo.txt");
        Files.createDirectories(SCRIPTS);
        Path file = SCRIPTS.resolve(name);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Script not found: " + name);
        try (var stream = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            byte[] data = stream.readNBytes(LIMIT + 1);
            if (data.length > LIMIT) throw new IOException("Script is too large (8 KiB limit)");
            return new String(data, StandardCharsets.UTF_8);
        }
    }

    private static final class LocalMenu extends Screen {
        private String status;
        private String draft;
        private EditBoxWidget editor;
        LocalMenu(String source, String status) {
            super(Text.literal("OptimizerGOVNO"));
            this.draft = source;
            this.status = status;
        }

        @Override protected void init() {
            int w = Math.min(440, width - 24);
            int x = (width - w) / 2;
            int y = 42;
            int h = Math.max(32, height - 122);
            editor = EditBoxWidget.builder()
                .x(x).y(y)
                .placeholder(Text.literal("Enter local actions"))
                .textColor(0xFFE6D6FF).textShadow(true)
                .cursorColor(0xFFFFFFFF).hasBackground(true).hasOverlay(true)
                .build(textRenderer, w, h, Text.literal("Script editor"));
            editor.setMaxLength(LIMIT);
            editor.setText(draft);
            editor.setChangeListener(value -> draft = value);
            addDrawableChild(editor);
            int third = (w - 8) / 3;
            addDrawableChild(ButtonWidget.builder(Text.literal("Execute"),
                b -> runScript(editor.getText())).dimensions(x, y+h+8, third, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Clear"),
                b -> { editor.setText(""); status = "Cleared."; })
                .dimensions(x+third+4, y+h+8, third, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Close"),
                b -> close()).dimensions(x+2*(third+4), y+h+8, w-2*(third+4), 20).build());
        }

        private void runScript(String input) {
            if (client == null || !localWorld(client)) {
                status = "Unavailable outside private singleplayer";
                return;
            }
            List<String> commands = new ArrayList<>();
            for (String line : input.split("[;\\r\\n]+")) {
                String action = line.strip().toUpperCase(Locale.ROOT);
                if (action.isEmpty() || action.startsWith("#")) continue;
                if (!ACTIONS.contains(action)) { status = "Unknown action: " + action.substring(0, Math.min(32, action.length())); return; }
                commands.add(action);
            }
            if (commands.isEmpty() || commands.size() > 16) {
                status = "Use 1-16 supported actions."; return;
            }
            for (String action : commands) {
                if (!localWorld(client)) return;
                String result = runAction(action);
                client.player.sendMessage(Text.literal("[OptimizerGOVNO] " + result), false);
                status = result;
            }
        }

        private String runAction(String action) {
            var player = client.player;
            return switch (action) {
                case "COORDS" -> {
                    var p = player.getBlockPos();
                    yield "XYZ: " + p.getX() + " / " + p.getY() + " / " + p.getZ();
                }
                case "TARGET" -> {
                    if (client.crosshairTarget instanceof BlockHitResult hit
                            && hit.getType() == HitResult.Type.BLOCK) {
                        var p = hit.getBlockPos();
                        var id = Registries.BLOCK.getId(client.world.getBlockState(p).getBlock());
                        yield id + " @ " + p.getX() + ", " + p.getY() + ", " + p.getZ();
                    }
                    yield "No targeted block.";
                }
                case "DAY", "NIGHT", "CLEAR_WEATHER" -> {
                    var network = client.getNetworkHandler();
                    if (network == null) yield "Not connected";
                    String command = switch (action) {
                        case "DAY" -> "time set day";
                        case "NIGHT" -> "time set night";
                        default -> "weather clear";
                    };
                    network.sendChatCommand(command);
                    yield "Command sent; game permissions apply.";
                }
                default -> "Unknown action.";
            };
        }

        @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFD4A0FF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("COORDS | TARGET | DAY | NIGHT | CLEAR_WEATHER"), width / 2, 26, 0xFFBBBBBB);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, height - 35, 0xFFFFFFFF);
        }
        @Override public boolean shouldPause() { return false; }
    }
}

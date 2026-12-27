package dev.smetanik.pushmenu;

import dev.smetanik.pushmenu.mixin.ChatHudAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PushMenuClient implements ClientModInitializer {
    /** Команда без слэша. */
    private static final String COMMAND = "push";

    private static final StyleSpriteSource FONT =
            new StyleSpriteSource.Font(Identifier.of("pushmenu", "hint"));

    @Override
    public void onInitializeClient() {
        Modules.load();
        Watermark.register();
        // правый Shift открывает меню (клавишу можно сменить в настройках управления)
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.pushmenu.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Hud.tick(mc);
            while (menuKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
            }
        });
        // запасной способ: команда /helper
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("helper").executes(context -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new MenuScreen()));
                    return 1;
                })));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) ->
                    render(ctx, mouseX, mouseY));

            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
                if (click.button() != 0) return true;
                // проверяем, что клик именно по сообщению игрока
                String target = findPlayer(MinecraftClient.getInstance(), (int) click.x(), (int) click.y());
                if (target == null) return true;
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendChatCommand(COMMAND + " " + target);
                }
                mc.setScreen(null);
                return false;
            });
        });
    }

    private void render(DrawContext ctx, int mouseX, int mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        String name = findPlayer(mc, mouseX, mouseY);
        if (name == null) return;

        Text label = Text.literal("/" + COMMAND + " " + name)
                .setStyle(Style.EMPTY.withFont(FONT));
        int w = mc.textRenderer.getWidth(label) + 18;
        int h = 20;
        int x = Math.min(mouseX + 10, ctx.getScaledWindowWidth() - w - 2);
        int y = Math.max(mouseY - h - 2, 2);

        Shapes.pill(ctx, x, y, w, h, 0xA8000000);
        ctx.drawText(mc.textRenderer, label, x + 9, y + 6, 0xFFFFFFFF, false);
    }

    /** Ник игрока из сообщения под мышкой или null. */
    private String findPlayer(MinecraftClient mc, int mouseX, int mouseY) {
        if (!Modules.PUSH.enabled || mc.getNetworkHandler() == null || mc.player == null) return null;

        ChatHudAccessor chat = (ChatHudAccessor) mc.inGameHud.getChatHud();
        List<ChatHudLine.Visible> lines = chat.pushmenu$getVisibleMessages();

        double scale = mc.options.getChatScale().getValue();
        int lineHeight = (int) (9.0 * (mc.options.getChatLineSpacing().getValue() + 1.0));
        double width = mc.options.getChatWidth().getValue() * 280 + 40;
        int pageLines = (int) ((mc.options.getChatHeightFocused().getValue() * 160 + 20) / lineHeight);

        double x = mouseX / scale - 4;
        int bottom = (int) Math.floor((mc.getWindow().getScaledHeight() - 40) / scale);
        double fromBottom = bottom - mouseY / scale;
        if (x < -4 || x > width / scale + 4 || fromBottom < 0) return null;

        int row = (int) (fromBottom / lineHeight);
        int index = row + chat.pushmenu$getScrolledLines();
        if (row >= pageLines || index >= lines.size()) return null;

        // сообщение может занимать несколько строк — собираем целиком
        int start = index;
        while (start > 0 && !lines.get(start).endOfEntry()) start--;
        int end = start;
        while (end + 1 < lines.size() && !lines.get(end + 1).endOfEntry()) end++;

        StringBuilder text = new StringBuilder();
        for (int i = end; i >= start; i--) {
            lines.get(i).content().accept((pos, style, codePoint) -> {
                text.appendCodePoint(codePoint);
                return true;
            });
            text.append(' ');
        }

        // берём ник, который стоит в сообщении раньше всех (это автор)
        String self = mc.player.getGameProfile().name();
        String best = null;
        int bestPos = Integer.MAX_VALUE;
        for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
            String name = entry.getProfile().name();
            if (!name.matches("[A-Za-z0-9_]{3,16}")) continue;
            Matcher m = Pattern.compile("(?<![A-Za-z0-9_])" + name + "(?![A-Za-z0-9_])").matcher(text);
            if (m.find() && m.start() < bestPos) {
                bestPos = m.start();
                best = name;
            }
        }
        return self.equals(best) ? null : best;
    }
}
